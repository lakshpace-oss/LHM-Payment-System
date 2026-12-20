package lhm.treatment;

import java.math.BigDecimal;
import lhm.ocl.Ocl;
import lhm.util.Money;

/**
 * A vaccination. The case study says vaccinations carry a variable additional
 * fee, so cost = base cost + variable fee (<<extend>> Apply Variable Additional Fee).
 */
public class VaccinationItem extends TreatmentItem {

    private final String vaccineName;
    private final BigDecimal variableFee;

    public VaccinationItem(String itemId, String vaccineName, BigDecimal baseCost, BigDecimal variableFee) {
        super(itemId, "Vaccination: " + vaccineName, baseCost);
        Ocl.check(variableFee != null && !Money.isNegative(variableFee), "BR04",
                "Item " + itemId + ": variable fee must not be negative");
        this.vaccineName = vaccineName;
        this.variableFee = Money.round(variableFee);
    }

    @Override
    public BigDecimal calculateCost() {
        return getBaseCost().add(variableFee);
    }

    @Override
    public String getTreatmentType() {
        return "VACCINATION";
    }

    public String getVaccineName() {
        return vaccineName;
    }

    public BigDecimal getVariableFee() {
        return variableFee;
    }
}
