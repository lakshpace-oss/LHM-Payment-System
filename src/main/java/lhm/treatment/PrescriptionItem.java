package lhm.treatment;

import java.math.BigDecimal;
import lhm.util.Money;

/**
 * A prescription or repeat prescription. A practitioner may suspend or cancel
 * it at any time (case study); a cancelled prescription is not charged.
 */
public class PrescriptionItem extends TreatmentItem {

    private final boolean repeat;
    private boolean suspended;
    private boolean cancelled;

    public PrescriptionItem(String itemId, String description, BigDecimal baseCost, boolean repeat) {
        super(itemId, (repeat ? "Repeat prescription: " : "Prescription: ") + description, baseCost);
        this.repeat = repeat;
    }

    @Override
    public BigDecimal calculateCost() {
        return cancelled ? Money.ZERO : getBaseCost();
    }

    @Override
    public String getTreatmentType() {
        return "PRESCRIPTION";
    }

    public void suspend() {
        suspended = true;
    }

    public void cancel() {
        cancelled = true;
    }

    public boolean isRepeat() {
        return repeat;
    }

    public boolean isSuspended() {
        return suspended;
    }

    public boolean isCancelled() {
        return cancelled;
    }
}
