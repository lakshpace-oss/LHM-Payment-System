package lhm;

import static lhm.OclAssert.assertViolates;
import static org.junit.Assert.assertEquals;

import java.time.LocalDate;
import lhm.app.SeedData;
import lhm.insurance.SurchargeRule;
import lhm.payment.ClientPayment;
import lhm.payment.InvoiceReceipt;
import lhm.payment.Payment;
import lhm.system.PaymentSystem;
import lhm.util.Money;
import org.junit.Before;
import org.junit.Test;

/**
 * One test (or more) per OCL business rule in the Task 2 catalogue.
 * Each test checks that the right rule ID is raised, so the tests act as an
 * executable specification of the OCL constraints.
 */
public class OclConstraintTest {

    private SeedData data;
    private PaymentSystem system;

    @Before
    public void setUp() {
        data = new SeedData();
        system = data.system;
        system.authenticateUser("P001", "khan#2026");
    }

    // ---------- BR06 pre-conditions of settlement
    @Test
    public void cannotPayBeforeFinalCostIsRecorded_BR06() {
        assertViolates("BR06", () -> system.payByClient("CRS-001", data.terminal));
    }

    @Test
    public void cannotPayWithProvisionalExternalCharge_BR06() {
        system.logout();
        system.authenticateUser("P002", "rahman#2026");
        system.recordFinalCost("CRS-003", Money.of("1020.00"), SeedData.TODAY);
        assertViolates("BR06", () -> system.payByClient("CRS-003", data.online));
        data.royalClinicCharge.confirm();
        assertEquals("Payment allowed once charge is confirmed",
                Money.of("1020.00"), system.payByClient("CRS-003", data.online).getAmountCollected());
    }

    // ---------- BR07 record final cost
    @Test
    public void onlyContactPractitionerMayRecordCost_BR07() {
        system.logout();
        system.authenticateUser("P002", "rahman#2026");          // Dr Rahman is not contact for CRS-001
        assertViolates("BR07", () -> system.recordFinalCost("CRS-001", Money.of("192.00"), SeedData.TODAY));
    }

    @Test
    public void completionDateCannotPrecedeStartDate_BR07() {
        assertViolates("BR07", () -> system.recordFinalCost("CRS-001", Money.of("192.00"),
                LocalDate.of(2026, 1, 1)));
    }

    @Test
    public void negativeFinalCostRejected_BR07() {
        assertViolates("BR07", () -> system.recordFinalCost("CRS-001", Money.of("-1.00"), SeedData.TODAY));
    }

    // ---------- BR08 insurance policy navigation
    @Test
    public void expiredPolicyRejected_BR08() {
        data.royalClinicCharge.confirm();
        system.logout();
        system.authenticateUser("P002", "rahman#2026");
        system.recordFinalCost("CRS-003", Money.of("1020.00"), SeedData.TODAY);
        assertViolates("BR08", () -> system.claimFromInsurer("CRS-003", "POL-3003", data.legacy));
    }

    @Test
    public void policyOfAnotherClientRejected_BR08() {
        system.recordFinalCost("CRS-001", Money.of("192.00"), SeedData.TODAY);
        assertViolates("BR08", () -> system.claimFromInsurer("CRS-001", "POL-1001", data.legacy));
    }

    // ---------- BR09 insurer / surcharge limits
    @Test
    public void surchargeRateMustBeBetweenZeroAndOne_BR09() {
        assertViolates("BR09", () -> new SurchargeRule("OPERATION", null, 1.5));
        assertViolates("BR09", () -> new SurchargeRule("OPERATION", null, -0.1));
    }

    // ---------- BR10 invariant: never overpaid
    @Test
    public void courseCannotBeOverpaid_BR10() {
        system.recordFinalCost("CRS-001", Money.of("192.00"), SeedData.TODAY);
        ClientPayment extra = new ClientPayment("X-1", data.course1, Money.of("500.00"), SeedData.TODAY, data.online);
        extra.process();
        assertViolates("BR10", () -> data.course1.addPayment(extra));
    }

    // ---------- BR11 close only when fully paid
    @Test
    public void cannotCloseUnpaidCourse_BR11() {
        system.recordFinalCost("CRS-001", Money.of("192.00"), SeedData.TODAY);
        assertViolates("BR11", () -> system.closeCourse("CRS-001"));
    }

    // ---------- BR12 payment multiplicity / amount
    @Test
    public void paymentNeedsExactlyOneGateway_BR12() {
        assertViolates("BR12", () -> new ClientPayment("X-2", data.course1, Money.of("10.00"), SeedData.TODAY, null));
    }

    @Test
    public void paymentAmountMustBePositive_BR12() {
        assertViolates("BR12", () -> new ClientPayment("X-3", data.course1, Money.ZERO, SeedData.TODAY, data.online));
    }

    // ---------- BR13 receipt pre-conditions and 0..1 multiplicity
    @Test
    public void onlyOneReceiptPerPayment_BR13() {
        system.recordFinalCost("CRS-001", Money.of("192.00"), SeedData.TODAY);
        Payment p = system.payByClient("CRS-001", data.terminal);    // receipt issued automatically
        assertViolates("BR13", () -> InvoiceReceipt.generate("DUP", p, SeedData.TODAY));
    }

    @Test
    public void noReceiptForFailedPayment_BR13() {
        ClientPayment p = new ClientPayment("X-4", data.course1, Money.of("900.00"), SeedData.TODAY, data.terminal);
        p.process();   // declined: above terminal card limit
        assertViolates("BR13", () -> InvoiceReceipt.generate("R", p, SeedData.TODAY));
    }
}
