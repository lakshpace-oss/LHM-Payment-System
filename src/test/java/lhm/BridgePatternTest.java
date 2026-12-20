package lhm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import lhm.app.SeedData;
import lhm.gateway.PaymentGateway;
import lhm.gateway.TransactionResult;
import lhm.payment.ClientPayment;
import lhm.payment.PaymentStatus;
import lhm.util.Money;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests for the Bridge pattern: the same Payment abstraction works with any
 * PaymentGateway implementor, and the gateway can be swapped at run time.
 */
public class BridgePatternTest {

    /** Test double (stub) implementor that records the calls it receives. */
    static class RecordingGateway implements PaymentGateway {
        final List<String> calls = new ArrayList<>();
        boolean approve = true;

        @Override
        public TransactionResult executeTransaction(BigDecimal amount, String reference) {
            calls.add("execute " + reference + " " + amount);
            return new TransactionResult(approve, "STUB-" + reference, approve ? "ok" : "declined");
        }

        @Override
        public boolean verifyTransaction(String reference) {
            return calls.stream().anyMatch(c -> c.contains(reference));
        }

        @Override
        public boolean cancelTransaction(String reference) {
            calls.add("cancel " + reference);
            return true;
        }

        @Override
        public String getChannelName() {
            return "Stub";
        }
    }

    private SeedData data;

    @Before
    public void setUp() {
        data = new SeedData();
    }

    @Test
    public void paymentDelegatesToItsGateway() {
        RecordingGateway stub = new RecordingGateway();
        ClientPayment p = new ClientPayment("T-1", data.course1, Money.of("50.00"), SeedData.TODAY, stub);
        assertTrue(p.process());
        assertEquals(1, stub.calls.size());
        assertEquals("execute T-1 50.00", stub.calls.get(0));
        assertEquals("STUB-T-1", p.getTransactionRef());
    }

    @Test
    public void samePaymentTypeWorksWithEveryConcreteGateway() {
        PaymentGateway[] gateways = {data.online, data.terminal, data.legacy};
        int n = 0;
        for (PaymentGateway g : gateways) {
            ClientPayment p = new ClientPayment("T-G" + (n++), data.course1, Money.of("100.00"), SeedData.TODAY, g);
            assertTrue(g.getChannelName(), p.process());
            assertTrue(g.verifyTransaction(p.getPaymentId()));
        }
    }

    @Test
    public void gatewayCanBeSwappedAtRunTime() {
        RecordingGateway stub = new RecordingGateway();
        stub.approve = false;
        ClientPayment p = new ClientPayment("T-2", data.course1, Money.of("50.00"), SeedData.TODAY, stub);
        assertFalse(p.process());
        assertEquals(PaymentStatus.FAILED, p.getStatus());

        p.setGateway(data.online);   // switch implementor without changing the payment class
        assertTrue(p.process());
        assertEquals(PaymentStatus.COMPLETED, p.getStatus());
    }

    @Test
    public void refundCancelsThroughTheSameGateway() {
        RecordingGateway stub = new RecordingGateway();
        ClientPayment p = new ClientPayment("T-3", data.course1, Money.of("20.00"), SeedData.TODAY, stub);
        p.process();
        assertTrue(p.refund());
        assertEquals(PaymentStatus.REFUNDED, p.getStatus());
        assertEquals("cancel T-3", stub.calls.get(1));
        assertEquals(Money.ZERO, p.getAmountCollected());
    }

    @Test
    public void unavailableOnlineGatewayFailsGracefully() {
        data.online.setAvailable(false);
        ClientPayment p = new ClientPayment("T-4", data.course1, Money.of("20.00"), SeedData.TODAY, data.online);
        assertFalse(p.process());
        assertTrue(p.getFailureReason().contains("unavailable"));
    }
}
