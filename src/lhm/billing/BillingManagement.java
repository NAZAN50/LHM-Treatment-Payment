package lhm.billing;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import lhm.treatment.TreatmentCourse;

/** Keeps the invoices and the payment records (an in-memory "ledger"). */
public class BillingManagement implements IBilling {

    private Map<String, Invoice> invoices = new HashMap<>();
    private int nextInvoiceNumber = 1001;

    @Override
    public Invoice createInvoice(TreatmentCourse course) {
        String id = "INV-" + nextInvoiceNumber++;
        Invoice invoice = new Invoice(id, course.getCourseId(), course.getCharges());

        // additional charges from the case study
        if (course.isRestarted()) {
            invoice.applySurcharge(course.getRestartFee());
        }
        invoice.applySurcharge(course.getExternalCharges());

        invoices.put(id, invoice);
        return invoice;
    }

    @Override
    public Invoice findInvoice(String invoiceId) {
        return invoices.get(invoiceId);
    }

    @Override
    public BigDecimal calculateTotal(String invoiceId) {
        Invoice invoice = findInvoice(invoiceId);
        return invoice == null ? BigDecimal.ZERO : invoice.calculateTotal();
    }

    @Override
    public void applySurcharge(String invoiceId, BigDecimal amount) {
        Invoice invoice = findInvoice(invoiceId);
        if (invoice != null) {
            invoice.applySurcharge(amount);
        }
    }

    @Override
    public void recordPayment(String invoiceId, Payment payment) {
        Invoice invoice = findInvoice(invoiceId);
        if (invoice == null) {
            throw new IllegalArgumentException("Unknown invoice " + invoiceId);
        }
        invoice.recordPayment(payment);
    }

    @Override
    public BigDecimal getBalance(String invoiceId) {
        Invoice invoice = findInvoice(invoiceId);
        return invoice == null ? BigDecimal.ZERO : invoice.getOutstandingBalance();
    }

    @Override
    public Payment findPayment(String paymentId) {
        for (Invoice invoice : invoices.values()) {
            for (Payment p : invoice.getPayments()) {
                if (p.getPaymentId().equals(paymentId)) {
                    return p;
                }
            }
        }
        return null;
    }
}
