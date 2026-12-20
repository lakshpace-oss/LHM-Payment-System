package lhm.gateway;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * Bridge pattern - ConcreteImplementor A.
 * Web-service channel for online and multi-platform payments. The real web
 * service is simulated in memory; setAvailable(false) simulates an outage.
 */
public class OnlineGateway implements PaymentGateway {

    private final String endpointUrl;
    private final Map<String, BigDecimal> transactions = new HashMap<>();
    private boolean available = true;

    public OnlineGateway(String endpointUrl) {
        this.endpointUrl = endpointUrl;
    }

    @Override
    public TransactionResult executeTransaction(BigDecimal amount, String reference) {
        if (!available) {
            return new TransactionResult(false, reference, "Online gateway " + endpointUrl + " unavailable");
        }
        transactions.put(reference, amount);
        return new TransactionResult(true, "WEB-" + reference, "Approved by " + endpointUrl);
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
        return "Online (web service)";
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public String getEndpointUrl() {
        return endpointUrl;
    }
}
