package lhm.users;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lhm.insurance.InsurancePolicy;
import lhm.payment.InvoiceReceipt;

/** The patient who receives treatment and pays for it. */
public class Client extends User {

    private final String clientId;
    private final String address;
    private final List<InsurancePolicy> policies = new ArrayList<>();   // Client 1 -- 0..* InsurancePolicy
    private final List<InvoiceReceipt> receipts = new ArrayList<>();

    public Client(String clientId, String name, String email, String password, String address) {
        super(clientId, name, email, password);
        this.clientId = clientId;
        this.address = address;
    }

    @Override
    public Role getRole() {
        return Role.CLIENT;
    }

    public void addPolicy(InsurancePolicy policy) {
        policies.add(policy);
    }

    public List<InsurancePolicy> getPolicies() {
        return Collections.unmodifiableList(policies);
    }

    public void addReceipt(InvoiceReceipt receipt) {
        receipts.add(receipt);
    }

    /** Returns the receipt for a payment, or null if none has been issued. */
    public InvoiceReceipt viewReceipt(String paymentId) {
        for (InvoiceReceipt r : receipts) {
            if (r.getPayment().getPaymentId().equals(paymentId)) {
                return r;
            }
        }
        return null;
    }

    public List<InvoiceReceipt> getReceipts() {
        return Collections.unmodifiableList(receipts);
    }

    public String getClientId() {
        return clientId;
    }

    public String getAddress() {
        return address;
    }
}
