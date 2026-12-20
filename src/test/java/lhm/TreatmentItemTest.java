package lhm;

import static lhm.OclAssert.assertViolates;
import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;
import lhm.treatment.ConsultationItem;
import lhm.treatment.MedicineItem;
import lhm.treatment.OperationItem;
import lhm.treatment.PrescriptionItem;
import lhm.treatment.TreatmentItem;
import lhm.treatment.VaccinationItem;
import lhm.util.Money;
import org.junit.Test;

/** Unit tests for the TreatmentItem hierarchy: polymorphic pricing and invariant BR04. */
public class TreatmentItemTest {

    @Test
    public void operationCostIsBaseCost() {
        assertEquals(Money.of("1800.00"), new OperationItem("I1", "Knee", Money.of("1800.00")).calculateCost());
    }

    @Test
    public void vaccinationAddsVariableFee() {
        assertEquals(Money.of("45.00"),
                new VaccinationItem("I2", "Flu", Money.of("30.00"), Money.of("15.00")).calculateCost());
    }

    @Test
    public void consultationAddsVariableFee() {
        assertEquals(Money.of("100.00"),
                new ConsultationItem("I3", "Check-up", 20, Money.of("80.00"), Money.of("20.00")).calculateCost());
    }

    @Test
    public void medicineMultipliesUnitCostByQuantity() {
        assertEquals(Money.of("35.00"), new MedicineItem("I4", "Amoxicillin", Money.of("2.50"), 14).calculateCost());
    }

    @Test
    public void cancelledPrescriptionIsNotCharged() {
        PrescriptionItem p = new PrescriptionItem("I5", "Repeat", Money.of("12.00"), true);
        assertEquals(Money.of("12.00"), p.calculateCost());
        p.cancel();
        assertEquals(Money.ZERO, p.calculateCost());
    }

    @Test
    public void polymorphicCallThroughSuperclassReference() {
        List<TreatmentItem> items = Arrays.asList(
                new OperationItem("A", "Op", Money.of("100.00")),
                new VaccinationItem("B", "Flu", Money.of("10.00"), Money.of("5.00")),
                new MedicineItem("C", "Tab", Money.of("1.00"), 3));
        String[] expected = {"100.00", "15.00", "3.00"};
        for (int i = 0; i < items.size(); i++) {
            assertEquals(Money.of(expected[i]), items.get(i).calculateCost());   // same call, different behaviour
        }
    }

    @Test
    public void negativeBaseCostViolatesBR04() {
        assertViolates("BR04", () -> new OperationItem("X", "Bad", Money.of("-1.00")));
    }

    @Test
    public void negativeVariableFeeViolatesBR04() {
        assertViolates("BR04", () -> new VaccinationItem("X", "Flu", Money.of("10.00"), Money.of("-2.00")));
    }

    @Test
    public void zeroMedicineQuantityViolatesBR04() {
        assertViolates("BR04", () -> new MedicineItem("X", "Tab", Money.of("1.00"), 0));
    }
}
