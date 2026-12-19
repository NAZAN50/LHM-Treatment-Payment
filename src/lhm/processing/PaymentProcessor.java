package lhm.processing;

import java.math.BigDecimal;

import lhm.billing.Invoice;
import lhm.payment.PaymentResult;

/**
 * Bridge pattern - the "Implementor".
 * Describes HOW a charge gets settled. TreatmentCharge only ever talks to this
 * interface, never to PatientPayment or InsurancePayment directly.
 * (This is the IPaymentProcessor interface in the component model.)
 */
public interface PaymentProcessor {

    PaymentResult processPayment(Invoice invoice, BigDecimal amount);

    String getMethodName();
}
