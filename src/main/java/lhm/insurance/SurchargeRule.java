package lhm.insurance;

import java.math.BigDecimal;
import lhm.ocl.Ocl;
import lhm.treatment.MedicineItem;
import lhm.treatment.TreatmentItem;
import lhm.util.Money;

/**
 * A policy surcharge for a treatment type (and optionally a medicine type).
 *
 * OCL BR09a: context SurchargeRule inv validRate: self.rate >= 0 and self.rate <= 1
 */
public class SurchargeRule {

    private final String treatmentType;
    private final String medicineType;   // null = applies to every item of the treatment type
    private final double rate;

    public SurchargeRule(String treatmentType, String medicineType, double rate) {
        Ocl.check(rate >= 0 && rate <= 1, "BR09", "Surcharge rate must be between 0 and 1");
        this.treatmentType = treatmentType;
        this.medicineType = medicineType;
        this.rate = rate;
    }

    public boolean appliesTo(TreatmentItem item) {
        if (!item.getTreatmentType().equals(treatmentType)) {
            return false;
        }
        if (medicineType == null) {
            return true;
        }
        return item instanceof MedicineItem
                && ((MedicineItem) item).getTabletType().equalsIgnoreCase(medicineType);
    }

    public BigDecimal getSurcharge(BigDecimal base) {
        return Money.round(base.multiply(BigDecimal.valueOf(rate)));
    }

    public String getTreatmentType() {
        return treatmentType;
    }

    public String getMedicineType() {
        return medicineType;
    }

    public double getRate() {
        return rate;
    }
}
