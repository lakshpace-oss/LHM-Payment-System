package lhm.treatment;

import java.math.BigDecimal;
import lhm.ocl.Ocl;
import lhm.util.Money;

/** A consultation or check-up. Cost = base cost + variable additional fee. */
public class ConsultationItem extends TreatmentItem {

    private final int durationMins;
    private final BigDecimal variableFee;

    public ConsultationItem(String itemId, String description, int durationMins,
                            BigDecimal baseCost, BigDecimal variableFee) {
        super(itemId, "Consultation: " + description, baseCost);
        Ocl.check(durationMins > 0, "BR04", "Item " + itemId + ": consultation duration must be positive");
        Ocl.check(variableFee != null && !Money.isNegative(variableFee), "BR04",
                "Item " + itemId + ": variable fee must not be negative");
        this.durationMins = durationMins;
        this.variableFee = Money.round(variableFee);
    }

    @Override
    public BigDecimal calculateCost() {
        return getBaseCost().add(variableFee);
    }

    @Override
    public String getTreatmentType() {
        return "CONSULTATION";
    }

    public int getDurationMins() {
        return durationMins;
    }

    public BigDecimal getVariableFee() {
        return variableFee;
    }
}
