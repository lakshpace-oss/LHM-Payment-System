package lhm.payment;

import java.math.BigDecimal;
import java.time.LocalDate;
import lhm.ocl.Ocl;
import lhm.treatment.TreatmentItem;
import lhm.util.Money;

/**
 * Invoice / receipt issued for a successful payment.
 *
 * OCL BR13: context InvoiceReceipt::generate(p : Payment)
 *           pre:  p.status = PaymentStatus::COMPLETED or p.status = PaymentStatus::PARTIALLY_COVERED
 *           pre:  p.receipt->isEmpty()            -- multiplicity 0..1
 *           post: p.receipt = self
 */
public class InvoiceReceipt {

    private final String documentId;
    private final Payment payment;
    private final LocalDate issueDate;
    private final BigDecimal totalAmount;

    private InvoiceReceipt(String documentId, Payment payment, LocalDate issueDate) {
        this.documentId = documentId;
        this.payment = payment;
        this.issueDate = issueDate;
        this.totalAmount = payment.getAmountCollected();
    }

    /** Factory that enforces BR13 before creating the receipt. */
    public static InvoiceReceipt generate(String documentId, Payment payment, LocalDate issueDate) {
        Ocl.check(payment.isSuccessful(), "BR13",
                "A receipt can only be issued for a successful payment (" + payment.getStatus() + ")");
        Ocl.check(payment.getReceipt() == null, "BR13",
                "Payment " + payment.getPaymentId() + " already has a receipt (0..1)");
        InvoiceReceipt receipt = new InvoiceReceipt(documentId, payment, issueDate);
        payment.attachReceipt(receipt);
        return receipt;
    }

    public String print() {
        StringBuilder sb = new StringBuilder();
        sb.append("  ---------------- LHM INVOICE / RECEIPT ----------------\n");
        sb.append(String.format("  Receipt %s   Date %s   Payment %s%n", documentId, issueDate, payment.getPaymentId()));
        sb.append(String.format("  Client: %s   Course: %s%n",
                payment.getCourse().getClient().getName(), payment.getCourse().getCourseId()));
        for (TreatmentItem item : payment.getCourse().getItems()) {
            sb.append("   ").append(item).append('\n');
        }
        sb.append(String.format("  Paid via %s, ref %s%n", payment.getGateway().getChannelName(),
                payment.getTransactionRef()));
        sb.append(String.format("  AMOUNT PAID: %s%n", Money.format(totalAmount)));
        sb.append("  -------------------------------------------------------");
        return sb.toString();
    }

    public String getDocumentId() {
        return documentId;
    }

    public Payment getPayment() {
        return payment;
    }

    public LocalDate getIssueDate() {
        return issueDate;
    }

    public BigDecimal getTotal() {
        return totalAmount;
    }
}
