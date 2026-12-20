package lhm.gateway;

import java.math.BigDecimal;

/**
 * Bridge pattern - Implementor.
 * Declares the low-level channel operations. Payment (the Abstraction) holds a
 * reference to a PaymentGateway and delegates the actual transaction to it, so
 * payment types and payment channels can vary independently.
 */
public interface PaymentGateway {

    TransactionResult executeTransaction(BigDecimal amount, String reference);

    boolean verifyTransaction(String reference);

    boolean cancelTransaction(String reference);

    /** Name of the channel, shown on receipts and logs. */
    String getChannelName();
}
