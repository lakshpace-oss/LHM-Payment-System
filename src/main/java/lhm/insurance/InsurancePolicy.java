package lhm.insurance;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lhm.treatment.TreatmentItem;
import lhm.users.Client;
import lhm.util.Money;

/** A client's insurance policy, issued by one insurer, owning its surcharge rules. */
public class InsurancePolicy {

    private final String policyNumber;
    private final Insurer insurer;      // Insurer 1 -- 0..* InsurancePolicy
    private final Client holder;        // Client 1 -- 0..* InsurancePolicy
    private final LocalDate validFrom;
    private final LocalDate validTo;
    private final BigDecimal coverageLimit;
    private final List<SurchargeRule> rules = new ArrayList<>();   // 1 <>-- 0..*

    public InsurancePolicy(String policyNumber, Insurer insurer, Client holder,
                           LocalDate validFrom, LocalDate validTo, BigDecimal coverageLimit) {
        this.policyNumber = policyNumber;
        this.insurer = insurer;
        this.holder = holder;
        this.validFrom = validFrom;
        this.validTo = validTo;
        this.coverageLimit = Money.round(coverageLimit);
        holder.addPolicy(this);
    }

    public void addRule(SurchargeRule rule) {
        rules.add(rule);
    }

    public boolean isValid(LocalDate date) {
        return !date.isBefore(validFrom) && !date.isAfter(validTo);
    }

    /** Sum of the surcharges that apply to the given items. */
    public BigDecimal calculateSurcharge(List<TreatmentItem> items) {
        BigDecimal total = Money.ZERO;
        for (TreatmentItem item : items) {
            for (SurchargeRule rule : rules) {
                if (rule.appliesTo(item)) {
                    total = total.add(rule.getSurcharge(item.calculateCost()));
                }
            }
        }
        return total;
    }

    public String getPolicyNumber() {
        return policyNumber;
    }

    public Insurer getInsurer() {
        return insurer;
    }

    public Client getHolder() {
        return holder;
    }

    public BigDecimal getCoverageLimit() {
        return coverageLimit;
    }

    public LocalDate getValidTo() {
        return validTo;
    }

    public List<SurchargeRule> getRules() {
        return Collections.unmodifiableList(rules);
    }
}
