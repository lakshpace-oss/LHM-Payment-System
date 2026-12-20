package lhm;

import org.junit.runner.RunWith;
import org.junit.runners.Suite;

/** Runs every test class in one go (NetBeans: right-click -> Test File). */
@RunWith(Suite.class)
@Suite.SuiteClasses({
        TreatmentItemTest.class,
        CostCalculatorTest.class,
        AuthenticationTest.class,
        ProcessTreatmentPaymentTest.class,
        OclConstraintTest.class,
        BridgePatternTest.class
})
public class AllTests {
}
