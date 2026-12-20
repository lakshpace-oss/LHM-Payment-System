package lhm.treatment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lhm.ocl.Ocl;
import lhm.payment.Payment;
import lhm.users.Client;
import lhm.users.Practitioner;
import lhm.util.Money;

/**
 * The treatment course being paid for. It owns its items and external charges
 * (composition) and is linked to its client and contact practitioner.
 *
 * OCL BR10:  context TreatmentCourse
 *            inv notOverpaid: self.getTotalPaid() <= self.getAmountDue()
 */
public class TreatmentCourse {

    private final String courseId;
    private final Client client;                         // Client 1 -- 0..* TreatmentCourse
    private final Practitioner contactPractitioner;      // Practitioner 1 -- 0..* TreatmentCourse
    private final List<Practitioner> otherPractitioners = new ArrayList<>();
    private final LocalDate startDate;
    private LocalDate completionDate;
    private final BigDecimal estimatedCost;
    private BigDecimal finalCost;
    private BigDecimal insuranceSurcharge = Money.ZERO;
    private boolean restarted;
    private CourseStatus status = CourseStatus.IN_PROGRESS;
    private final List<TreatmentItem> items = new ArrayList<>();                 // 1 <>-- 1..*
    private final List<ExternalServiceCharge> externalCharges = new ArrayList<>(); // 1 <>-- 0..*
    private final List<Payment> payments = new ArrayList<>();                    // 1 -- 0..*

    public TreatmentCourse(String courseId, Client client, Practitioner contactPractitioner,
                           LocalDate startDate, BigDecimal estimatedCost) {
        if (client == null || contactPractitioner == null) {
            throw new IllegalArgumentException("A course needs a client and a contact practitioner");
        }
        this.courseId = courseId;
        this.client = client;
        this.contactPractitioner = contactPractitioner;
        this.startDate = startDate;
        this.estimatedCost = Money.round(estimatedCost);
    }

    public void addItem(TreatmentItem item) {
        items.add(item);
    }

    public void addExternalCharge(ExternalServiceCharge charge) {
        externalCharges.add(charge);
    }

    public void addPractitioner(Practitioner p) {
        otherPractitioners.add(p);
    }

    /** Restarting an existing treatment applies a restart fee (case study). */
    public void restart() {
        restarted = true;
        status = CourseStatus.IN_PROGRESS;
    }

    public void markReadyForPayment() {
        status = CourseStatus.READY_FOR_PAYMENT;
    }

    public void setFinalCost(BigDecimal cost) {
        this.finalCost = Money.round(cost);
        this.status = CourseStatus.COST_RECORDED;
    }

    public void setCompletionDate(LocalDate date) {
        this.completionDate = date;
    }

    public void addInsuranceSurcharge(BigDecimal surcharge) {
        insuranceSurcharge = insuranceSurcharge.add(Money.round(surcharge));
    }

    /** Adds a payment and checks invariant BR10 (no over-payment). */
    public void addPayment(Payment payment) {
        payments.add(payment);
        Ocl.check(getTotalPaid().compareTo(getAmountDue()) <= 0, "BR10",
                "Course " + courseId + " would be overpaid");
    }

    public void setStatus(CourseStatus status) {
        this.status = status;
    }

    public void close() {
        status = CourseStatus.CLOSED;
    }

    /** Amount the course must be paid: final cost plus any insurance surcharge. */
    public BigDecimal getAmountDue() {
        return finalCost == null ? Money.ZERO : finalCost.add(insuranceSurcharge);
    }

    /** Sum of money actually collected by successful payments. */
    public BigDecimal getTotalPaid() {
        BigDecimal total = Money.ZERO;
        for (Payment p : payments) {
            total = total.add(p.getAmountCollected());
        }
        return total;
    }

    public BigDecimal getOutstanding() {
        return getAmountDue().subtract(getTotalPaid());
    }

    public boolean allExternalChargesConfirmed() {
        for (ExternalServiceCharge c : externalCharges) {
            if (!c.isConfirmed()) {
                return false;
            }
        }
        return true;
    }

    public List<TreatmentItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public List<ExternalServiceCharge> getExternalCharges() {
        return Collections.unmodifiableList(externalCharges);
    }

    public List<Payment> getPayments() {
        return Collections.unmodifiableList(payments);
    }

    public List<Practitioner> getOtherPractitioners() {
        return Collections.unmodifiableList(otherPractitioners);
    }

    public String getCourseId() {
        return courseId;
    }

    public Client getClient() {
        return client;
    }

    public Practitioner getContactPractitioner() {
        return contactPractitioner;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getCompletionDate() {
        return completionDate;
    }

    public BigDecimal getEstimatedCost() {
        return estimatedCost;
    }

    public BigDecimal getFinalCost() {
        return finalCost;
    }

    public BigDecimal getInsuranceSurcharge() {
        return insuranceSurcharge;
    }

    public boolean isRestarted() {
        return restarted;
    }

    public CourseStatus getStatus() {
        return status;
    }
}
