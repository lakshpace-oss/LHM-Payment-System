package lhm.payment;

import java.math.BigDecimal;
import java.time.LocalDate;
import lhm.gateway.PaymentGateway;
import lhm.gateway.TransactionResult;
import lhm.ocl.Ocl;
import lhm.treatment.TreatmentCourse;
import lhm.util.Money;

/**
 * Bridge pattern - Abstraction.
 * A payment against a treatment course. WHAT is paid (self-pay or insurance
 * claim) is decided by the subclass; HOW the money moves is delegated to the
 * PaymentGateway held in the 'gateway' field (the bridge).
 *
 * OCL BR12: context Payment inv hasGateway: self.gateway->size() = 1
 *           context Payment inv positiveAmount: self.amount > 0
 */
public abstract class Payment {

    private final String paymentId;
    private final TreatmentCourse course;       // TreatmentCourse 1 -- 0..* Payment
    private final BigDecimal amount;
    private final LocalDate paymentDate;
    private PaymentStatus status = PaymentStatus.PENDING;
    private PaymentGateway gateway;             // Payment 0..* <>-- 1 PaymentGateway (bridge)
    private InvoiceReceipt receipt;             // Payment 1 -- 0..1 InvoiceReceipt
    private BigDecimal amountCollected = Money.ZERO;
    private String failureReason;
    private String transactionRef;

    protected Payment(String paymentId, TreatmentCourse course, BigDecimal amount,
                      LocalDate paymentDate, PaymentGateway gateway) {
        Ocl.check(amount != null && amount.compareTo(BigDecimal.ZERO) > 0, "BR12",
                "Payment amount must be greater than zero");
        Ocl.check(gateway != null, "BR12", "A payment must have exactly one payment gateway");
        this.paymentId = paymentId;
        this.course = course;
        this.amount = Money.round(amount);
        this.paymentDate = paymentDate;
        this.gateway = gateway;
    }

    /** Polymorphic: each payment type processes itself differently. */
    public abstract boolean process();

    /** Changes the channel, e.g. to retry a failed payment another way. */
    public void setGateway(PaymentGateway gateway) {
        Ocl.check(gateway != null, "BR12", "A payment must have exactly one payment gateway");
        this.gateway = gateway;
    }

    /** Delegates the low-level transaction to the gateway (the bridge call). */
    protected TransactionResult charge(BigDecimal value, String reference) {
        TransactionResult result = gateway.executeTransaction(value, reference);
        if (result.isSuccess()) {
            transactionRef = result.getReference();
        } else {
            failureReason = result.getMessage();
        }
        return result;
    }

    public void markFailed(String reason) {
        status = PaymentStatus.FAILED;
        failureReason = reason;
        amountCollected = Money.ZERO;
    }

    protected void setStatus(PaymentStatus status) {
        this.status = status;
    }

    protected void setAmountCollected(BigDecimal value) {
        this.amountCollected = Money.round(value);
    }

    protected void setFailureReason(String reason) {
        this.failureReason = reason;
    }

    void attachReceipt(InvoiceReceipt receipt) {
        this.receipt = receipt;
    }

    public boolean isSuccessful() {
        return status == PaymentStatus.COMPLETED || status == PaymentStatus.PARTIALLY_COVERED;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public TreatmentCourse getCourse() {
        return course;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getPaymentDate() {
        return paymentDate;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public PaymentGateway getGateway() {
        return gateway;
    }

    public InvoiceReceipt getReceipt() {
        return receipt;
    }

    public BigDecimal getAmountCollected() {
        return amountCollected;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public String getTransactionRef() {
        return transactionRef;
    }
}
