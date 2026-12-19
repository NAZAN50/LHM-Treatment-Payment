package lhm.ui;

import java.math.BigDecimal;

import lhm.billing.Invoice;
import lhm.payment.IPaymentManagement;
import lhm.payment.PaymentRequest;
import lhm.payment.PaymentResult;
import lhm.processing.PaymentMethodType;
import lhm.treatment.TreatmentCharge;

/**
 * Very simple console front end. It only talks to the IPaymentManagement
 * interface, so it could be swapped for a web or mobile UI later.
 */
public class PaymentUI {

    private String sessionId;
    private IPaymentManagement payments;

    public PaymentUI(IPaymentManagement payments) {
        this.payments = payments;
        this.sessionId = "S-" + (System.currentTimeMillis() % 100000);
    }

    public void showInvoice(String invoiceId) {
        Invoice invoice = payments.getInvoice(invoiceId);
        displayInvoice(invoice, payments.getOutstandingBalance(invoiceId));
    }

    public void displayInvoice(Invoice invoice, BigDecimal balance) {
        System.out.println("  Invoice " + invoice.getInvoiceId() + " for course " + invoice.getCourseId()
                + "  [" + invoice.getStatus() + "]");
        for (TreatmentCharge c : invoice.getCharges()) {
            System.out.printf("    %-40s GBP %9s%n", c.getDescription(), c.calculateAmount());
        }
        if (invoice.getSurcharges().signum() > 0) {
            System.out.printf("    %-40s GBP %9s%n", "Fees and surcharges", invoice.getSurcharges());
        }
        System.out.printf("    %-40s GBP %9s%n", "Total", invoice.calculateTotal());
        System.out.printf("    %-40s GBP %9s%n", "Outstanding", balance);
    }

    /** In a real UI the client would pick these on screen. */
    public PaymentRequest selectPaymentMethod(String invoiceId, PaymentMethodType method, String detail) {
        if (method == PaymentMethodType.INSURANCE) {
            return new PaymentRequest(invoiceId, null, method, detail, null);
        }
        return new PaymentRequest(invoiceId, null, method, null, detail);
    }

    public PaymentResult pay(PaymentRequest request) {
        PaymentResult result = payments.processTreatmentPayment(request);
        showResult(result);
        return result;
    }

    public void showResult(PaymentResult result) {
        if (result.isSuccess()) {
            System.out.println("  OK: " + result.getMessage());
            String receipt = payments.issueReceipt(result.getPaymentId());
            if (receipt != null) {
                System.out.println("  Receipt: " + receipt + " | total paid now GBP " + result.getAmountSettled());
            }
        } else {
            System.out.println("  FAILED: " + result.getMessage());
        }
    }

    public String getSessionId() { return sessionId; }
}
