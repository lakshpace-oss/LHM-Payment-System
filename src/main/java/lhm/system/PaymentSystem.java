package lhm.system;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lhm.gateway.PaymentGateway;
import lhm.insurance.InsurancePolicy;
import lhm.ocl.Ocl;
import lhm.payment.ClientPayment;
import lhm.payment.InsurancePayment;
import lhm.payment.InvoiceReceipt;
import lhm.payment.Payment;
import lhm.payment.PaymentStatus;
import lhm.treatment.CourseStatus;
import lhm.treatment.TreatmentCourse;
import lhm.users.User;
import lhm.util.Money;

/**
 * System class, Facade and Bridge "Client" for the Process Treatment Payment
 * use case. Each public method maps onto one use case from the A1 model; the
 * work itself is delegated to the domain classes, so no pricing or payment
 * rule lives here - only the flow and the pre/post-condition checks.
 *
 * OCL BR01: context PaymentSystem::retrieveTreatmentCourse(courseId : String) : TreatmentCourse
 *           pre: self.currentUser <> null and self.currentUser.isAuthenticated()
 *           (every other use-case method calls retrieveTreatmentCourse first)
 */
public class PaymentSystem {

    private final Map<String, TreatmentCourse> courses = new LinkedHashMap<>();   // 1 <>-- 0..*
    private final Map<String, Payment> payments = new LinkedHashMap<>();          // 1 <>-- 0..*
    private final List<User> users = new ArrayList<>();                           // 1 <>-- 0..*
    private final List<TransactionLog> logs = new ArrayList<>();                  // 1 <*>-- 0..*
    private final AuthenticationService authService = new AuthenticationService();
    private final CostCalculator costCalculator;
    private final LocalDate today;
    private User currentUser;
    private int paymentSeq = 1;
    private int receiptSeq = 1;
    private int notificationSeq = 1;
    private int logSeq = 1;

    public PaymentSystem(BigDecimal restartFee, LocalDate today) {
        this.costCalculator = new CostCalculator(restartFee);
        this.today = today;
    }

    // ------------------------------------------------------------ setup

    public void registerUser(User user) {
        users.add(user);
        authService.register(user);
    }

    public void addCourse(TreatmentCourse course) {
        courses.put(course.getCourseId(), course);
    }

    // ------------------------------------------------------------ 1. Authenticate User

    public User authenticateUser(String userId, String password) {
        boolean ok = authService.authenticate(userId, password);
        if (!ok) {
            logTransaction(userId, "Login failed" + (authService.isLocked(userId) ? " - account locked" : ""));
            throw new SecurityException("Access denied for " + userId
                    + (authService.isLocked(userId) ? " (account locked)" : ""));
        }
        currentUser = authService.getUser(userId);
        logTransaction(userId, "Logged in as " + currentUser.getRole());
        return currentUser;
    }

    public void logout() {
        if (currentUser != null) {
            currentUser.logout();
            logTransaction(currentUser.getUserId(), "Logged out");
            currentUser = null;
        }
    }

    // ------------------------------------------------------------ 2. Retrieve Treatment Course & Items

    public TreatmentCourse retrieveTreatmentCourse(String courseId) {
        Ocl.check(currentUser != null && currentUser.isAuthenticated(), "BR01",
                "User must be authenticated to access course " + courseId);
        TreatmentCourse course = courses.get(courseId);
        if (course == null) {
            throw new IllegalArgumentException("No treatment course " + courseId);
        }
        return course;
    }

    // ------------------------------------------------------------ 3. Calculate Final Cost

    public BigDecimal calculateFinalCost(String courseId) {
        TreatmentCourse course = retrieveTreatmentCourse(courseId);
        BigDecimal cost = costCalculator.calculateFinalCost(course);
        logTransaction(currentUser.getUserId(), "Calculated final cost of " + courseId + " = " + Money.format(cost));
        return cost;
    }

    // ------------------------------------------------------------ 4. Record Final Cost & Completion Date

    /**
     * OCL BR07: context PaymentSystem::recordFinalCost(courseId, cost, completionDate)
     *   pre:  self.currentUser = course.contactPractitioner
     *   pre:  cost >= 0 and completionDate >= course.startDate
     *   post: course.finalCost = cost and course.completionDate = completionDate
     *         and course.status = CourseStatus::COST_RECORDED
     */
    public void recordFinalCost(String courseId, BigDecimal cost, LocalDate completionDate) {
        TreatmentCourse course = retrieveTreatmentCourse(courseId);
        Ocl.check(currentUser == course.getContactPractitioner(), "BR07",
                "Only the contact practitioner (" + course.getContactPractitioner().getName()
                        + ") may record the final cost");
        Ocl.check(cost != null && !Money.isNegative(cost), "BR07", "Final cost must not be negative");
        Ocl.check(completionDate != null && !completionDate.isBefore(course.getStartDate()), "BR07",
                "Completion date cannot be before the start date " + course.getStartDate());

        course.setFinalCost(cost);
        course.setCompletionDate(completionDate);

        Ocl.check(course.getFinalCost().compareTo(Money.round(cost)) == 0
                        && course.getStatus() == CourseStatus.COST_RECORDED, "BR07",
                "Final cost was not recorded");
        logTransaction(currentUser.getUserId(), "Recorded final cost " + Money.format(cost)
                + " and completion date " + completionDate + " for " + courseId);
    }

    // ------------------------------------------------------------ 5. Settle Payment (generalised)

    public Payment settlePayment(String courseId, PaymentMethod method, PaymentGateway gateway, String policyNo) {
        if (method == PaymentMethod.SELF_PAY) {
            return payByClient(courseId, gateway);
        }
        return claimFromInsurer(courseId, policyNo, gateway);
    }

    /** Specialisation: Pay by Client. */
    public ClientPayment payByClient(String courseId, PaymentGateway gateway) {
        TreatmentCourse course = checkReadyForSettlement(courseId);
        ClientPayment payment = new ClientPayment(nextPaymentId(), course, course.getOutstanding(), today, gateway);
        boolean ok = payment.process();            // polymorphic call -> gateway (bridge)
        afterProcessing(payment, ok);
        return payment;
    }

    /**
     * Specialisation: Claim from Insurer (<<include>> Apply Insurance Surcharges).
     *
     * OCL BR08: context PaymentSystem::claimFromInsurer(courseId, policyNo, gateway)
     *   pre: course.client.policies->exists(p | p.policyNumber = policyNo)
     *   pre: course.client.policies->select(p | p.policyNumber = policyNo)
     *            ->forAll(p | p.isValid(today))
     */
    public InsurancePayment claimFromInsurer(String courseId, String policyNo, PaymentGateway gateway) {
        TreatmentCourse course = checkReadyForSettlement(courseId);
        InsurancePolicy policy = null;
        for (InsurancePolicy p : course.getClient().getPolicies()) {   // navigation course.client.policies
            if (p.getPolicyNumber().equals(policyNo)) {
                policy = p;
            }
        }
        Ocl.check(policy != null, "BR08", "Policy " + policyNo + " is not held by "
                + course.getClient().getName());
        Ocl.check(policy.isValid(today), "BR08", "Policy " + policyNo + " is not valid on " + today
                + " (expired " + policy.getValidTo() + ")");

        BigDecimal surcharge = policy.calculateSurcharge(course.getItems());
        BigDecimal claimAmount = course.getOutstanding().add(surcharge);
        InsurancePayment payment = new InsurancePayment(nextPaymentId(), course, claimAmount, today, gateway, policy);
        boolean ok = payment.process();
        if (payment.isSuccessful()) {
            course.addInsuranceSurcharge(surcharge);   // surcharge is due only when the insurer pays
        }
        afterProcessing(payment, ok);
        return payment;
    }

    // ------------------------------------------------------------ <<extend>> Collect Balance from Client

    public ClientPayment collectBalance(String paymentId, PaymentGateway gateway) {
        Payment payment = getPayment(paymentId);
        if (!(payment instanceof InsurancePayment)
                || (payment.getStatus() != PaymentStatus.PARTIALLY_COVERED
                    && payment.getStatus() != PaymentStatus.REJECTED)) {
            throw new IllegalStateException("No balance to collect for payment " + paymentId);
        }
        logTransaction(currentUser.getUserId(), "Collecting balance "
                + Money.format(payment.getCourse().getOutstanding()) + " from client");
        return payByClient(payment.getCourse().getCourseId(), gateway);
    }

    // ------------------------------------------------------------ <<extend>> Handle Payment Failure

    public void handlePaymentFailure(String paymentId) {
        Payment payment = getPayment(paymentId);
        if (payment.getStatus() != PaymentStatus.REJECTED) {
            payment.markFailed(payment.getFailureReason());
        }
        if (payment.getTransactionRef() != null) {
            payment.getGateway().cancelTransaction(payment.getPaymentId());
        }
        TreatmentCourse course = payment.getCourse();
        course.setStatus(CourseStatus.PAYMENT_OUTSTANDING);
        notify(course, "Payment " + paymentId + " for " + course.getCourseId() + " was not completed: "
                + payment.getFailureReason() + ". Outstanding: " + Money.format(course.getOutstanding()));
        logTransaction(currentUser.getUserId(), "Payment " + paymentId + " " + payment.getStatus()
                + " - " + payment.getFailureReason());
    }

    // ------------------------------------------------------------ 8. Issue Invoice / Receipt

    public InvoiceReceipt issueInvoiceReceipt(String paymentId) {
        Payment payment = getPayment(paymentId);
        InvoiceReceipt receipt = InvoiceReceipt.generate("RCT-" + (receiptSeq++), payment, today);
        payment.getCourse().getClient().addReceipt(receipt);
        logTransaction(currentUser.getUserId(), "Issued receipt " + receipt.getDocumentId() + " for " + paymentId);
        return receipt;
    }

    // ------------------------------------------------------------ 9. Send Payment Notification

    public void sendPaymentNotification(String paymentId) {
        Payment payment = getPayment(paymentId);
        TreatmentCourse course = payment.getCourse();
        notify(course, "Payment " + paymentId + " of " + Money.format(payment.getAmountCollected())
                + " received for " + course.getCourseId() + " via " + payment.getGateway().getChannelName()
                + ". Outstanding: " + Money.format(course.getOutstanding()));
    }

    // ------------------------------------------------------------ 10. Close course / log

    /**
     * OCL BR11: context PaymentSystem::closeCourse(courseId)
     *   pre:  course.getOutstanding() = 0
     *   post: course.status = CourseStatus::CLOSED
     */
    public void closeCourse(String courseId) {
        TreatmentCourse course = retrieveTreatmentCourse(courseId);
        Ocl.check(course.getFinalCost() != null && course.getOutstanding().signum() == 0, "BR11",
                "Course " + courseId + " cannot be closed - outstanding "
                        + Money.format(course.getOutstanding()));
        course.close();
        logTransaction(currentUser.getUserId(), "Closed course " + courseId);
    }

    public void logTransaction(String userId, String action) {
        logs.add(new TransactionLog("L" + (logSeq++), userId, action));
    }

    // ------------------------------------------------------------ queries

    /** A full list of treatment courses may be requested by the site manager at any time. */
    public Collection<TreatmentCourse> getAllCourses() {
        return Collections.unmodifiableCollection(courses.values());
    }

    public Payment getPayment(String paymentId) {
        Payment p = payments.get(paymentId);
        if (p == null) {
            throw new IllegalArgumentException("No payment " + paymentId);
        }
        return p;
    }

    public List<TransactionLog> getLogs() {
        return Collections.unmodifiableList(logs);
    }

    public AuthenticationService getAuthService() {
        return authService;
    }

    public CostCalculator getCostCalculator() {
        return costCalculator;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    // ------------------------------------------------------------ private helpers

    /**
     * OCL BR06: context PaymentSystem::settlePayment(courseId, method, gateway, policyNo)
     *   pre: course.status = CourseStatus::COST_RECORDED or course.status = CourseStatus::PAYMENT_OUTSTANDING
     *   pre: course.externalCharges->forAll(c | c.status = ChargeStatus::CONFIRMED)
     */
    private TreatmentCourse checkReadyForSettlement(String courseId) {
        TreatmentCourse course = retrieveTreatmentCourse(courseId);
        Ocl.check(course.getStatus() == CourseStatus.COST_RECORDED
                        || course.getStatus() == CourseStatus.PAYMENT_OUTSTANDING, "BR06",
                "Course " + courseId + " is not ready for payment (status " + course.getStatus() + ")");
        Ocl.check(course.allExternalChargesConfirmed(), "BR06",
                "Course " + courseId + " has provisional external hospital charges - cost is provisional");
        return course;
    }

    private void afterProcessing(Payment payment, boolean ok) {
        TreatmentCourse course = payment.getCourse();
        payments.put(payment.getPaymentId(), payment);
        course.addPayment(payment);   // checks invariant BR10
        logTransaction(currentUser.getUserId(), payment.getClass().getSimpleName() + " " + payment.getPaymentId()
                + " " + Money.format(payment.getAmount()) + " via " + payment.getGateway().getChannelName()
                + " -> " + payment.getStatus());
        if (!ok) {
            handlePaymentFailure(payment.getPaymentId());
            return;
        }
        issueInvoiceReceipt(payment.getPaymentId());
        sendPaymentNotification(payment.getPaymentId());
        if (course.getOutstanding().signum() == 0) {
            course.setStatus(CourseStatus.PAID);
            closeCourse(course.getCourseId());
        } else {
            course.setStatus(CourseStatus.PAYMENT_OUTSTANDING);
        }
    }

    private void notify(TreatmentCourse course, String message) {
        List<User> recipients = Arrays.asList(course.getClient(), course.getContactPractitioner());
        new Notification("N" + (notificationSeq++), message, today, recipients).send();
    }

    private String nextPaymentId() {
        return String.format("PAY-%03d", paymentSeq++);
    }
}
