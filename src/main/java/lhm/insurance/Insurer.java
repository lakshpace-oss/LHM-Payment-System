package lhm.insurance;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import lhm.util.Money;

/**
 * External insurance company. It receives claims and either confirms the
 * amount payable (up to the policy coverage limit) or rejects the claim.
 * The insurer's own system is simulated in memory.
 */
public class Insurer {

    private final String insurerId;
    private final String name;
    private final String contactEmail;
    private final Map<String, BigDecimal> claimAmounts = new HashMap<>();
    private final Map<String, InsurancePolicy> claimPolicies = new HashMap<>();
    private final Set<String> blockedPolicies = new HashSet<>();
    private final Map<String, String> rejections = new HashMap<>();
    private int nextClaimNo = 1;

    public Insurer(String insurerId, String name, String contactEmail) {
        this.insurerId = insurerId;
        this.name = name;
        this.contactEmail = contactEmail;
    }

    /** Registers a claim and returns its claim number. */
    public String receiveClaim(InsurancePolicy policy, BigDecimal amount) {
        String claimNo = insurerId + "-CLM" + (nextClaimNo++);
        claimAmounts.put(claimNo, amount);
        claimPolicies.put(claimNo, policy);
        if (blockedPolicies.contains(policy.getPolicyNumber())) {
            rejectClaim(claimNo, "Policy " + policy.getPolicyNumber() + " is on hold");
        }
        return claimNo;
    }

    /** Amount the insurer will pay: min(claim, coverage limit), or 0 if rejected. */
    public BigDecimal confirmAmountPayable(String claimNo) {
        if (rejections.containsKey(claimNo)) {
            return Money.ZERO;
        }
        BigDecimal claimed = claimAmounts.get(claimNo);
        BigDecimal limit = claimPolicies.get(claimNo).getCoverageLimit();
        return claimed.min(limit);
    }

    public void rejectClaim(String claimNo, String reason) {
        rejections.put(claimNo, reason);
    }

    public String getRejectionReason(String claimNo) {
        return rejections.get(claimNo);
    }

    /** Test/demo helper: makes the insurer reject every claim on this policy. */
    public void blockPolicy(String policyNumber) {
        blockedPolicies.add(policyNumber);
    }

    public String getInsurerId() {
        return insurerId;
    }

    public String getName() {
        return name;
    }

    public String getContactEmail() {
        return contactEmail;
    }
}
