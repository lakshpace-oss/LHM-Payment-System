package lhm.treatment;

import java.math.BigDecimal;

/** An operation. Cost = base cost. */
public class OperationItem extends TreatmentItem {

    private final String operationType;

    public OperationItem(String itemId, String operationType, BigDecimal baseCost) {
        super(itemId, "Operation: " + operationType, baseCost);
        this.operationType = operationType;
    }

    @Override
    public BigDecimal calculateCost() {
        return getBaseCost();
    }

    @Override
    public String getTreatmentType() {
        return "OPERATION";
    }

    public String getOperationType() {
        return operationType;
    }
}
