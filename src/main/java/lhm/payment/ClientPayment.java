package lhm.payment;

import java.math.BigDecimal;
import java.time.LocalDate;
import lhm.gateway.PaymentGateway;
import lhm.gateway.TransactionResult;
import lhm.treatment.TreatmentCourse;

/**
 * Bridge pattern - RefinedAbstraction.
 * Direct payment by the client. The money is taken through whichever gateway
 * is attached (online, card terminal or legacy billing).
 */
public class ClientPayment extends Payment {

    public ClientPayment(String paymentId, TreatmentCourse course, BigDecimal amount,
                         LocalDate paymentDate, PaymentGateway gateway) {
        super(paymentId, course, amount, paymentDate, gateway);
    }

    @Override
    public boolean process() {
        TransactionResult result = charge(getAmount(), getPaymentId());
        if (result.isSuccess()) {
            setStatus(PaymentStatus.COMPLETED);
            setAmountCollected(getAmount());
            return true;
        }
        markFailed(result.getMessage());
        return false;
    }

    /** Refunds a completed client payment through the same gateway. */
    public boolean refund() {
        if (getStatus() != PaymentStatus.COMPLETED) {
            return false;
        }
        boolean cancelled = getGateway().cancelTransaction(getPaymentId());
        if (cancelled) {
            setStatus(PaymentStatus.REFUNDED);
            setAmountCollected(BigDecimal.ZERO);
        }
        return cancelled;
    }

    public String getPaymentMethod() {
        return getGateway().getChannelName();
    }
}
