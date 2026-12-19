package lhm.payment;

import java.math.BigDecimal;

import lhm.billing.Invoice;
import lhm.billing.PaymentStatus;
import lhm.insurance.InsuranceClaim;

/**
 * Provided interface of the Payment Management component.
 * These are the public methods of the PaymentSystem class in the class diagram.
 */
public interface IPaymentManagement {

    Invoice getInvoice(String invoiceId);

    Invoice generateInvoice(String courseId);

    BigDecimal getOutstandingBalance(String invoiceId);

    PaymentResult processTreatmentPayment(PaymentRequest request);

    InsuranceClaim submitInsuranceClaim(String invoiceId, String policyId);

    PaymentStatus checkPaymentStatus(String paymentId);

    String issueReceipt(String paymentId);
}
