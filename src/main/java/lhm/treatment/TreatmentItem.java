package lhm.treatment;

import java.math.BigDecimal;
import lhm.ocl.Ocl;
import lhm.util.Money;

/**
 * Abstract treatment item (abstraction). Each concrete item type overrides
 * calculateCost() with its own pricing rule (polymorphism).
 *
 * OCL BR04:  context TreatmentItem inv nonNegativeCost: self.baseCost >= 0
 */
public abstract class TreatmentItem {

    private final String itemId;
    private final String description;
    private final BigDecimal baseCost;

    protected TreatmentItem(String itemId, String description, BigDecimal baseCost) {
        Ocl.check(baseCost != null && !Money.isNegative(baseCost), "BR04",
                "Item " + itemId + ": base cost must not be negative");
        this.itemId = itemId;
        this.description = description;
        this.baseCost = Money.round(baseCost);
    }

    /** Polymorphic pricing rule implemented by every subclass. */
    public abstract BigDecimal calculateCost();

    /** Treatment type name, used by insurance SurchargeRules. */
    public abstract String getTreatmentType();

    public String getItemId() {
        return itemId;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getBaseCost() {
        return baseCost;
    }

    @Override
    public String toString() {
        return String.format("%-14s %-38s %12s", getTreatmentType(), description, Money.format(calculateCost()));
    }
}
