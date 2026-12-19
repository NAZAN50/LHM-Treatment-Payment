package lhm.processing;

import java.math.BigDecimal;

import lhm.billing.Invoice;
import lhm.payment.PaymentResult;

/** Bridge pattern - Concrete Implementor A: the client pays by card or bank transfer. */
public class PatientPayment implements PaymentProcessor {

    private static final int MAX_ATTEMPTS = 3;

    private PaymentMethodType method;
    private PaymentGateway gateway;
    private String cardToken;   // token from the gateway, we never keep real card numbers

    public PatientPayment(PaymentMethodType method, PaymentGateway gateway, String cardToken) {
        this.method = method;
        this.gateway = gateway;
        this.cardToken = cardToken;
    }

    @Override
    public PaymentResult processPayment(Invoice invoice, BigDecimal amount) {
        PaymentResult result = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            result = gateway.authorise(amount, cardToken);
            if (!result.isTimeout()) {
                break;
            }
            System.out.println("    (gateway timed out on attempt " + attempt + ", trying again)");
        }
        return result;
    }

    @Override
    public String getMethodName() {
        return method == PaymentMethodType.BANK_TRANSFER ? "Bank transfer" : "Card";
    }

    public PaymentMethodType getMethod() { return method; }
}
