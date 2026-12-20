package lhm.ocl;

/**
 * Small helper that turns an OCL expression into an executable check.
 * Every constraint in the system calls Ocl.check(...) so that all business
 * rules are enforced in the same, consistent way.
 */
public final class Ocl {

    private Ocl() {
        // utility class - no instances
    }

    /**
     * @param condition the OCL expression evaluated in Java (must be true)
     * @param ruleId    the business rule ID from the catalogue, e.g. "BR03"
     * @param message   human-readable description of the violation
     */
    public static void check(boolean condition, String ruleId, String message) {
        if (!condition) {
            throw new OclViolationException(ruleId, message);
        }
    }
}
