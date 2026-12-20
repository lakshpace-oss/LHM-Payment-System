package lhm.treatment;

import java.math.BigDecimal;
import lhm.ocl.Ocl;
import lhm.util.Money;

/**
 * A charge set by another hospital for a service included in the course.
 * It starts PROVISIONAL and must be CONFIRMED before payment (BR06).
 */
public class ExternalServiceCharge {

    private final String chargeId;
    private final OtherHospital hospital;   // OtherHospital 1 -- 0..* ExternalServiceCharge
    private final BigDecimal amount;
    private ChargeStatus status = ChargeStatus.PROVISIONAL;

    public ExternalServiceCharge(String chargeId, OtherHospital hospital, BigDecimal amount) {
        Ocl.check(amount != null && !Money.isNegative(amount), "BR04",
                "External charge " + chargeId + " must not be negative");
        this.chargeId = chargeId;
        this.hospital = hospital;
        this.amount = Money.round(amount);
    }

    public void confirm() {
        status = ChargeStatus.CONFIRMED;
    }

    public boolean isConfirmed() {
        return status == ChargeStatus.CONFIRMED;
    }

    public String getChargeId() {
        return chargeId;
    }

    public OtherHospital getHospital() {
        return hospital;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public ChargeStatus getStatus() {
        return status;
    }
}
