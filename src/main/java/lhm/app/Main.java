package lhm.app;

import java.math.BigDecimal;
import lhm.ocl.OclViolationException;
import lhm.payment.ClientPayment;
import lhm.payment.InsurancePayment;
import lhm.payment.Payment;
import lhm.system.PaymentMethod;
import lhm.system.PaymentSystem;
import lhm.system.TransactionLog;
import lhm.treatment.TreatmentCourse;
import lhm.treatment.TreatmentItem;
import lhm.users.User;
import lhm.util.Money;

/**
 * Console demonstration of the "Process Treatment Payment" use case.
 * Run this class (NetBeans: right-click Main.java -> Run File).
 */
public class Main {

    public static void main(String[] args) {
        SeedData d = new SeedData();
        PaymentSystem sys = d.system;

        heading("SCENARIO 1 - Main success path: self-pay at the card terminal (CRS-001)");
        sys.authenticateUser("P001", "khan#2026");
        printCourse(sys.retrieveTreatmentCourse("CRS-001"));
        BigDecimal cost1 = sys.calculateFinalCost("CRS-001");
        System.out.println("Calculated final cost : " + Money.format(cost1));
        sys.recordFinalCost("CRS-001", d.drKhan.reviewFinalCost(cost1), SeedData.TODAY);
        Payment p1 = sys.settlePayment("CRS-001", PaymentMethod.SELF_PAY, d.terminal, null);
        System.out.println("Payment " + p1.getPaymentId() + " -> " + p1.getStatus());
        System.out.println(p1.getReceipt().print());
        System.out.println("Course status : " + d.course1.getStatus());
        printInbox(d.sara);

        heading("SCENARIO 2 - Insurance claim, partial cover, balance paid online (CRS-002)");
        printCourse(sys.retrieveTreatmentCourse("CRS-002"));
        BigDecimal cost2 = sys.calculateFinalCost("CRS-002");
        System.out.println("Items " + Money.format(sys.getCostCalculator().sumItemCosts(d.course2.getItems()))
                + " + external " + Money.format(sys.getCostCalculator().addExternalCharges(d.course2))
                + " + restart fee " + Money.format(sys.getCostCalculator().applyRestartFee(d.course2))
                + " = " + Money.format(cost2));
        sys.recordFinalCost("CRS-002", cost2, SeedData.TODAY);
        InsurancePayment ip = (InsurancePayment) sys.settlePayment("CRS-002", PaymentMethod.INSURANCE,
                d.legacy, "POL-1001");
        System.out.println("Surcharge applied by policy : " + Money.format(d.course2.getInsuranceSurcharge()));
        System.out.println("Claim " + ip.getClaimNumber() + " for " + Money.format(ip.getAmount())
                + " -> insurer approved " + Money.format(ip.getAmountApproved()) + " (" + ip.getStatus() + ")");
        System.out.println("Balance left for client     : " + Money.format(d.course2.getOutstanding()));
        ClientPayment balance = sys.collectBalance(ip.getPaymentId(), d.online);
        System.out.println("Balance payment " + balance.getPaymentId() + " via " + balance.getPaymentMethod()
                + " -> " + balance.getStatus());
        System.out.println("Total paid " + Money.format(d.course2.getTotalPaid()) + " of "
                + Money.format(d.course2.getAmountDue()) + " -> course " + d.course2.getStatus());
        printInbox(d.james);
        sys.logout();

        heading("SCENARIO 3 - Provisional charge, declined card, retry online (CRS-003)");
        sys.authenticateUser("P002", "rahman#2026");
        BigDecimal cost3 = sys.calculateFinalCost("CRS-003");
        sys.recordFinalCost("CRS-003", cost3, SeedData.TODAY);
        tryRule(() -> sys.payByClient("CRS-003", d.terminal));
        System.out.println("Royal Clinic confirms its charge ...");
        d.royalClinicCharge.confirm();
        Payment declined = sys.payByClient("CRS-003", d.terminal);
        System.out.println("Payment " + declined.getPaymentId() + " -> " + declined.getStatus()
                + " (" + declined.getFailureReason() + ")");
        System.out.println("Course status : " + d.course3.getStatus());
        tryRule(() -> sys.closeCourse("CRS-003"));                                       // BR11 not paid
        tryRule(() -> sys.claimFromInsurer("CRS-003", "POL-3003", d.legacy));            // BR08 expired policy
        tryRule(() -> sys.claimFromInsurer("CRS-003", "POL-1001", d.legacy));            // BR08 not her policy
        Payment retry = sys.payByClient("CRS-003", d.online);
        System.out.println("Retry " + retry.getPaymentId() + " via " + retry.getGateway().getChannelName()
                + " -> " + retry.getStatus() + "; course " + d.course3.getStatus());
        printInbox(d.maria);

        heading("SCENARIO 4 - Business rules (OCL) rejecting invalid requests");
        tryRule(() -> sys.recordFinalCost("CRS-001", Money.of("10.00"), SeedData.TODAY));   // BR07 wrong practitioner
        tryRule(() -> sys.payByClient("CRS-003", d.online));                             // BR06 already closed
        tryRule(() -> sys.issueInvoiceReceipt(declined.getPaymentId()));                  // BR13 failed payment
        tryRule(() -> new lhm.treatment.OperationItem("X", "Bad", Money.of("-5.00")));    // BR04
        sys.logout();
        tryRule(() -> sys.calculateFinalCost("CRS-001"));                                 // BR01 not logged in
        for (int i = 0; i < 3; i++) {
            try {
                sys.authenticateUser("C003", "wrong-password");
            } catch (SecurityException e) {
                System.out.println("  Login attempt " + (i + 1) + ": " + e.getMessage());
            }
        }
        System.out.println("  Account C003 locked? " + sys.getAuthService().isLocked("C003") + "   (BR02)");

        heading("SITE MANAGER - all treatment courses");
        for (TreatmentCourse c : sys.getAllCourses()) {
            System.out.printf("  %-8s %-14s final %-14s paid %-14s %s%n", c.getCourseId(), c.getClient().getName(),
                    Money.format(c.getFinalCost()), Money.format(c.getTotalPaid()), c.getStatus());
        }

        heading("TRANSACTION LOG (audit trail)");
        for (TransactionLog log : sys.getLogs()) {
            System.out.println("  " + log);
        }
    }

    private static void tryRule(Runnable action) {
        try {
            action.run();
            System.out.println("  (no rule violated)");
        } catch (OclViolationException e) {
            System.out.println("  OCL rule blocked request: " + e.getMessage());
        }
    }

    private static void printCourse(TreatmentCourse c) {
        System.out.println("Course " + c.getCourseId() + " | client " + c.getClient().getName()
                + " | contact " + c.getContactPractitioner().getName() + " | restarted " + c.isRestarted());
        for (TreatmentItem item : c.getItems()) {
            System.out.println("   " + item);
        }
        c.getExternalCharges().forEach(ch -> System.out.println("   External: " + ch.getHospital().getName()
                + " " + Money.format(ch.getAmount()) + " [" + ch.getStatus() + "]"));
    }

    private static void printInbox(User u) {
        System.out.println("Notifications to " + u.getName() + ":");
        u.getNotifications().forEach(n -> System.out.println("  > " + n));
    }

    private static void heading(String title) {
        System.out.println();
        System.out.println("==========================================================================");
        System.out.println(title);
        System.out.println("==========================================================================");
    }
}
