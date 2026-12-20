package lhm.gateway;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * Bridge pattern - ConcreteImplementor C.
 * Connects to the hospital's existing legacy billing system, which is used
 * for insurer settlements. The legacy host is simulated in memory.
 */
public class LegacyBillingGateway implements PaymentGateway {

    private final String legacyHost;
    private final Map<String, BigDecimal> ledger = new HashMap<>();

    public LegacyBillingGateway(String legacyHost) {
        this.legacyHost = legacyHost;
    }

    @Override
    public TransactionResult executeTransaction(BigDecimal amount, String reference) {
        ledger.put(reference, amount);
        return new TransactionResult(true, "LEG-" + reference, "Posted to legacy billing at " + legacyHost);
    }

    @Override
    public boolean verifyTransaction(String reference) {
        return ledger.containsKey(reference);
    }

    @Override
    public boolean cancelTransaction(String reference) {
        return ledger.remove(reference) != null;
    }

    @Override
    public String getChannelName() {
        return "Legacy billing (" + legacyHost + ")";
    }

    public String getLegacyHost() {
        return legacyHost;
    }
}
