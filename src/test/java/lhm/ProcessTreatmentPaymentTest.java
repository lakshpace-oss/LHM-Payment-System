package lhm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import lhm.app.SeedData;
import lhm.payment.ClientPayment;
import lhm.payment.InsurancePayment;
import lhm.payment.Payment;
import lhm.payment.PaymentStatus;
import lhm.system.PaymentMethod;
import lhm.system.PaymentSystem;
import lhm.treatment.CourseStatus;
import lhm.util.Money;
import org.junit.Before;
import org.junit.Test;

/**
 * Integration tests of the whole "Process Treatment Payment" use case:
 * main success scenario and alternative flows A2, A3, A4 and A5.
 */
public class ProcessTreatmentPaymentTest {

    private SeedData data;
    private PaymentSystem system;

    @Before
    public void setUp() {
        data = new SeedData();
        system = data.system;
        system.authenticateUser("P001", "khan#2026");
    }

    private void recordCost(String courseId) {
        system.recordFinalCost(courseId, system.calculateFinalCost(courseId), SeedData.TODAY);
    }

    @Test
    public void mainSuccessScenario_selfPayClosesCourse() {
        recordCost("CRS-001");
        assertEquals(CourseStatus.COST_RECORDED, data.course1.getStatus());

        Payment p = system.settlePayment("CRS-001", PaymentMethod.SELF_PAY, data.terminal, null);

        assertEquals(PaymentStatus.COMPLETED, p.getStatus());
        assertEquals(Money.of("192.00"), p.getAmountCollected());
        assertNotNull("Receipt issued", p.getReceipt());
        assertEquals(p.getReceipt(), data.sara.viewReceipt(p.getPaymentId()));
        assertEquals(CourseStatus.CLOSED, data.course1.getStatus());
        assertTrue(data.terminal.verifyTransaction(p.getPaymentId()));
    }

    @Test
    public void notificationSentToClientAndPractitioner() {
        recordCost("CRS-001");
        system.payByClient("CRS-001", data.terminal);
        assertEquals(1, data.sara.getNotifications().size());
        assertEquals(1, data.drKhan.getNotifications().size());
        assertTrue(data.sara.getNotifications().get(0).contains("GBP 192.00"));
    }

    @Test
    public void insurancePartialCover_balanceCollectedFromClient_A2() {
        recordCost("CRS-002");
        InsurancePayment claim = (InsurancePayment) system.settlePayment("CRS-002",
                PaymentMethod.INSURANCE, data.legacy, "POL-1001");

        // surcharge = 5% x 1800 (operation) + 10% x 100 (insulin) = 100; claim = 2450 + 100
        assertEquals(Money.of("2550.00"), claim.getAmount());
        assertEquals(Money.of("2000.00"), claim.getAmountApproved());      // coverage limit
        assertEquals(PaymentStatus.PARTIALLY_COVERED, claim.getStatus());
        assertEquals(Money.of("550.00"), data.course2.getOutstanding());
        assertEquals(CourseStatus.PAYMENT_OUTSTANDING, data.course2.getStatus());

        ClientPayment balance = system.collectBalance(claim.getPaymentId(), data.online);
        assertEquals(Money.of("550.00"), balance.getAmount());
        assertEquals(Money.ZERO, data.course2.getOutstanding());
        assertEquals(CourseStatus.CLOSED, data.course2.getStatus());
    }

    @Test
    public void rejectedClaim_clientPaysFullAmountWithoutSurcharge_A3() {
        data.healthFirst.blockPolicy("POL-1001");
        recordCost("CRS-002");
        InsurancePayment claim = system.claimFromInsurer("CRS-002", "POL-1001", data.legacy);

        assertEquals(PaymentStatus.REJECTED, claim.getStatus());
        assertEquals(Money.ZERO, data.course2.getInsuranceSurcharge());
        assertEquals(Money.of("2450.00"), data.course2.getOutstanding());
        assertTrue(data.james.getNotifications().get(0).contains("not completed"));

        system.collectBalance(claim.getPaymentId(), data.online);
        assertEquals(CourseStatus.CLOSED, data.course2.getStatus());
    }

    @Test
    public void declinedPaymentHandledAndRetriedThroughAnotherGateway_A4() {
        data.royalClinicCharge.confirm();
        system.logout();
        system.authenticateUser("P002", "rahman#2026");
        recordCost("CRS-003");

        Payment declined = system.payByClient("CRS-003", data.terminal);     // 1020 > card limit 500
        assertEquals(PaymentStatus.FAILED, declined.getStatus());
        assertFalse(declined.isSuccessful());
        assertEquals(CourseStatus.PAYMENT_OUTSTANDING, data.course3.getStatus());
        assertEquals(Money.of("1020.00"), data.course3.getOutstanding());

        Payment retry = system.payByClient("CRS-003", data.online);
        assertEquals(PaymentStatus.COMPLETED, retry.getStatus());
        assertEquals(CourseStatus.CLOSED, data.course3.getStatus());
    }

    @Test
    public void everyStepIsLogged() {
        recordCost("CRS-001");
        system.payByClient("CRS-001", data.terminal);
        assertTrue(system.getLogs().stream().anyMatch(l -> l.getAction().startsWith("Closed course CRS-001")));
        assertTrue(system.getLogs().stream().allMatch(l -> l.getUserId().equals("P001")));
    }

    @Test
    public void siteManagerCanListAllCourses() {
        assertEquals(3, system.getAllCourses().size());
    }
}
