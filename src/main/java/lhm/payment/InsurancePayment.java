package lhm.payment;

import java.math.BigDecimal;
import java.time.LocalDate;
import lhm.gateway.PaymentGateway;
import lhm.gateway.TransactionResult;
import lhm.insurance.InsurancePolicy;
import lhm.ocl.Ocl;
import lhm.treatment.TreatmentCourse;
import lhm.util.Money;

/**
 * Bridge pattern - RefinedAbstraction.
 * Payment through the client's insurer. The claim is submitted to the insurer,
 * the approved amount is settled through the gateway, and any balance is left
 * for the client to pay (<<extend>> Collect Balance from Client).
 *
 * OCL BR09: context InsurancePayment::submitClaim()
 *           post: self.amountApproved >= 0 and self.amountApproved <= self.amount
 *                 and self.amountApproved <= self.policy.coverageLimit
 */
public class InsurancePayment extends Payment {

    private final InsurancePolicy policy;   // InsurancePayment 0..* -- 1 InsurancePolicy
    private String claimNumber;
    private BigDecimal amountApproved = Money.ZERO;

    public InsurancePayment(String paymentId, TreatmentCourse course, BigDecimal claimAmount,
                            LocalDate paymentDate, PaymentGateway gateway, InsurancePolicy policy) {
        super(paymentId, course, claimAmount, paymentDate, gateway);
        this.policy = policy;
    }

    /** Sends the claim to the insurer and records the approved amount. */
    public BigDecimal submitClaim() {
        claimNumber = policy.getInsurer().receiveClaim(policy, getAmount());
        amountApproved = policy.getInsurer().confirmAmountPayable(claimNumber);
        Ocl.check(!Money.isNegative(amountApproved)
                        && amountApproved.compareTo(getAmount()) <= 0
                        && amountApproved.compareTo(policy.getCoverageLimit()) <= 0,
                "BR09", "Approved amount must be between 0 and the claim/coverage limit");
        return amountApproved;
    }

    @Override
    public boolean process() {
        submitClaim();
        if (amountApproved.signum() == 0) {
            setStatus(PaymentStatus.REJECTED);
            setFailureReason(policy.getInsurer().getRejectionReason(claimNumber));
            return false;
        }
        TransactionResult result = charge(amountApproved, claimNumber);
        if (!result.isSuccess()) {
            markFailed(result.getMessage());
            return false;
        }
        setAmountCollected(amountApproved);
        setStatus(amountApproved.compareTo(getAmount()) < 0
                ? PaymentStatus.PARTIALLY_COVERED : PaymentStatus.COMPLETED);
        return true;
    }

    /** Amount of the claim not covered by the insurer. */
    public BigDecimal getBalance() {
        return getAmount().subtract(amountApproved);
    }

    public InsurancePolicy getPolicy() {
        return policy;
    }

    public String getClaimNumber() {
        return claimNumber;
    }

    public BigDecimal getAmountApproved() {
        return amountApproved;
    }
}
