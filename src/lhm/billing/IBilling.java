package lhm.billing;

import java.math.BigDecimal;

import lhm.treatment.TreatmentCourse;

/** Provided interface of the Billing Management component. */
public interface IBilling {

    Invoice createInvoice(TreatmentCourse course);

    Invoice findInvoice(String invoiceId);

    BigDecimal calculateTotal(String invoiceId);

    void applySurcharge(String invoiceId, BigDecimal amount);

    void recordPayment(String invoiceId, Payment payment);

    BigDecimal getBalance(String invoiceId);

    Payment findPayment(String paymentId);
}
