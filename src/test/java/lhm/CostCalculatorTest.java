package lhm;

import static lhm.OclAssert.assertViolates;
import static org.junit.Assert.assertEquals;

import java.time.LocalDate;
import lhm.app.SeedData;
import lhm.system.CostCalculator;
import lhm.treatment.TreatmentCourse;
import lhm.util.Money;
import org.junit.Before;
import org.junit.Test;

/** Unit tests for CostCalculator: post-condition BR05 and multiplicity BR03. */
public class CostCalculatorTest {

    private SeedData data;
    private CostCalculator calculator;

    @Before
    public void setUp() {
        data = new SeedData();
        calculator = new CostCalculator(Money.of("150.00"));
    }

    @Test
    public void simpleCourseCostIsSumOfItems() {
        assertEquals(Money.of("192.00"), calculator.calculateFinalCost(data.course1));
    }

    @Test
    public void restartedCourseWithExternalChargeMatchesBR05() {
        // BR05: items 2050 + external 250 + restart fee 150 = 2450
        assertEquals(Money.of("2050.00"), calculator.sumItemCosts(data.course2.getItems()));
        assertEquals(Money.of("250.00"), calculator.addExternalCharges(data.course2));
        assertEquals(Money.of("150.00"), calculator.applyRestartFee(data.course2));
        assertEquals(Money.of("2450.00"), calculator.calculateFinalCost(data.course2));
    }

    @Test
    public void restartFeeOnlyAppliesWhenRestarted() {
        assertEquals(Money.ZERO, calculator.applyRestartFee(data.course1));
        data.course1.restart();
        assertEquals(Money.of("342.00"), calculator.calculateFinalCost(data.course1));
    }

    @Test
    public void provisionalExternalChargeIsIncludedInCalculatedCost() {
        assertEquals(Money.of("1020.00"), calculator.calculateFinalCost(data.course3));
    }

    @Test
    public void courseWithoutItemsViolatesBR03() {
        TreatmentCourse empty = new TreatmentCourse("CRS-EMPTY", data.sara, data.drKhan,
                LocalDate.of(2026, 11, 1), Money.of("0.00"));
        assertViolates("BR03", () -> calculator.calculateFinalCost(empty));
    }

    @Test
    public void negativeRestartFeeViolatesBR04() {
        assertViolates("BR04", () -> new CostCalculator(Money.of("-1.00")));
    }
}
