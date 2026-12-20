package lhm.treatment;

import java.math.BigDecimal;
import lhm.ocl.Ocl;

/** Medicine / tablets. Cost = unit cost x quantity. */
public class MedicineItem extends TreatmentItem {

    private final String tabletType;
    private final int quantity;

    public MedicineItem(String itemId, String tabletType, BigDecimal unitCost, int quantity) {
        super(itemId, "Medicine: " + tabletType + " x" + quantity, unitCost);
        Ocl.check(quantity >= 1, "BR04", "Item " + itemId + ": medicine quantity must be at least 1");
        this.tabletType = tabletType;
        this.quantity = quantity;
    }

    @Override
    public BigDecimal calculateCost() {
        return getBaseCost().multiply(BigDecimal.valueOf(quantity));
    }

    @Override
    public String getTreatmentType() {
        return "MEDICINE";
    }

    public String getTabletType() {
        return tabletType;
    }

    public int getQuantity() {
        return quantity;
    }
}
