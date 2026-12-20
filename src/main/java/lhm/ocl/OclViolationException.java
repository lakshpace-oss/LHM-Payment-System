package lhm.ocl;

/**
 * Thrown when an OCL business rule (invariant, pre-condition or post-condition)
 * is violated at run time. The rule ID (e.g. "BR05") links the failure back to
 * the business rules catalogue in Task 2 of the report.
 */
public class OclViolationException extends RuntimeException {

    private final String ruleId;

    public OclViolationException(String ruleId, String message) {
        super("[" + ruleId + "] " + message);
        this.ruleId = ruleId;
    }

    public String getRuleId() {
        return ruleId;
    }
}
