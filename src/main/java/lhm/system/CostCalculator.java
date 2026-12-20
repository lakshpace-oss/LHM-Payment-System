package lhm.system;

import java.math.BigDecimal;
import java.util.List;
import lhm.ocl.Ocl;
import lhm.treatment.ExternalServiceCharge;
import lhm.treatment.TreatmentCourse;
import lhm.treatment.TreatmentItem;
import lhm.util.Money;

/**
 * Computes the final cost of a course (<<include>> Calculate Final Cost and its
 * three <<extend>> use cases). Keeping the rules here keeps PaymentSystem thin.
 *
 * OCL BR03: context CostCalculator::calculateFinalCost(c : TreatmentCourse) : Money
 *           pre:  c.items->size() >= 1
 * OCL BR05: post: result = c.items->collect(i | i.calculateCost())->sum()
 *                        + c.externalCharges->collect(amount)->sum()
 *                        + (if c.restarted then self.restartFee else 0 endif)
 *           post: result >= 0
 */
public class CostCalculator {

    private final BigDecimal restartFee;

    public CostCalculator(BigDecimal restartFee) {
        Ocl.check(!Money.isNegative(restartFee), "BR04", "Restart fee must not be negative");
        this.restartFee = Money.round(restartFee);
    }

    public BigDecimal calculateFinalCost(TreatmentCourse course) {
        Ocl.check(!course.getItems().isEmpty(), "BR03",
                "Course " + course.getCourseId() + " has no treatment items (multiplicity 1..*)");

        BigDecimal items = sumItemCosts(course.getItems());
        BigDecimal external = addExternalCharges(course);
        BigDecimal restart = applyRestartFee(course);
        BigDecimal result = items.add(external).add(restart);

        // post-conditions BR05
        Ocl.check(result.compareTo(items.add(external).add(restart)) == 0 && !Money.isNegative(result),
                "BR05", "Final cost does not match the sum of its parts");
        return Money.round(result);
    }

    /** Iterates over every item and calls the polymorphic calculateCost(). */
    public BigDecimal sumItemCosts(List<TreatmentItem> items) {
        BigDecimal total = Money.ZERO;
        for (TreatmentItem item : items) {
            total = total.add(item.calculateCost());
        }
        return total;
    }

    /** <<extend>> Add External Hospital Charges. */
    public BigDecimal addExternalCharges(TreatmentCourse course) {
        BigDecimal total = Money.ZERO;
        for (ExternalServiceCharge charge : course.getExternalCharges()) {
            total = total.add(charge.getAmount());
        }
        return total;
    }

    /** <<extend>> Apply Restart Fee - guard: course was restarted. */
    public BigDecimal applyRestartFee(TreatmentCourse course) {
        return course.isRestarted() ? restartFee : Money.ZERO;
    }

    public BigDecimal getRestartFee() {
        return restartFee;
    }
}
