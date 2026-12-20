package lhm.gateway;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * Bridge pattern - ConcreteImplementor B.
 * Card terminal at the surgery reception for walk-in clients. A card limit
 * is simulated so that a declined payment can be demonstrated and tested.
 */
public class TerminalGateway implements PaymentGateway {

    private final String terminalId;
    private final BigDecimal cardLimit;
    private final Map<String, BigDecimal> transactions = new HashMap<>();

    public TerminalGateway(String terminalId, BigDecimal cardLimit) {
        this.terminalId = terminalId;
        this.cardLimit = cardLimit;
    }

    @Override
    public TransactionResult executeTransaction(BigDecimal amount, String reference) {
        if (amount.compareTo(cardLimit) > 0) {
            return new TransactionResult(false, reference,
                    "Card declined at terminal " + terminalId + " (limit exceeded)");
        }
        transactions.put(reference, amount);
        return new TransactionResult(true, "TRM-" + reference, "Approved at terminal " + terminalId);
    }

    @Override
    public boolean verifyTransaction(String reference) {
        return transactions.containsKey(reference);
    }

    @Override
    public boolean cancelTransaction(String reference) {
        return transactions.remove(reference) != null;
    }

    @Override
    public String getChannelName() {
        return "Card terminal " + terminalId;
    }

    public String getTerminalId() {
        return terminalId;
    }
}
