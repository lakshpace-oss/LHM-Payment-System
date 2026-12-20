package lhm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import lhm.ocl.OclViolationException;

/** Test helper: asserts that an action violates a specific OCL business rule. */
public final class OclAssert {

    private OclAssert() {
    }

    public static OclViolationException assertViolates(String expectedRuleId, Runnable action) {
        try {
            action.run();
        } catch (OclViolationException e) {
            assertEquals("Wrong business rule violated", expectedRuleId, e.getRuleId());
            return e;
        }
        fail("Expected OCL rule " + expectedRuleId + " to be violated, but no exception was thrown");
        return null;
    }
}
