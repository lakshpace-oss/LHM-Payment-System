package lhm;

import static lhm.OclAssert.assertViolates;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import lhm.app.SeedData;
import lhm.system.AuthenticationService;
import lhm.system.PaymentSystem;
import lhm.users.User;
import org.junit.Before;
import org.junit.Test;

/** Tests for <<include>> Authenticate User and rules BR01 / BR02. */
public class AuthenticationTest {

    private SeedData data;
    private PaymentSystem system;

    @Before
    public void setUp() {
        data = new SeedData();
        system = data.system;
    }

    @Test
    public void validCredentialsReturnTheUser() {
        User u = system.authenticateUser("P001", "khan#2026");
        assertEquals(data.drKhan, u);
        assertTrue(u.isAuthenticated());
    }

    @Test(expected = SecurityException.class)
    public void wrongPasswordIsDenied() {
        system.authenticateUser("P001", "wrong");
    }

    @Test
    public void accountLocksAfterThreeFailures_BR02() {
        AuthenticationService auth = system.getAuthService();
        for (int i = 0; i < AuthenticationService.MAX_ATTEMPTS; i++) {
            assertFalse(auth.authenticate("C001", "wrong"));
        }
        assertTrue(auth.isLocked("C001"));
        assertFalse("Locked account must refuse even the right password", auth.authenticate("C001", "sara#123"));
    }

    @Test
    public void successfulLoginResetsFailedAttempts() {
        AuthenticationService auth = system.getAuthService();
        auth.authenticate("C001", "wrong");
        auth.authenticate("C001", "sara#123");
        assertEquals(0, auth.getFailedAttempts("C001"));
    }

    @Test
    public void unauthenticatedAccessViolatesBR01() {
        assertViolates("BR01", () -> system.retrieveTreatmentCourse("CRS-001"));
        assertViolates("BR01", () -> system.calculateFinalCost("CRS-001"));
    }

    @Test
    public void logoutRemovesAccess_BR01() {
        system.authenticateUser("P001", "khan#2026");
        system.logout();
        assertViolates("BR01", () -> system.retrieveTreatmentCourse("CRS-001"));
    }
}
