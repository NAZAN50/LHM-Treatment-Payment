package lhm.payment;

import java.math.BigDecimal;

import lhm.processing.PaymentMethodType;

/** What the client asks for when paying a bill. */
public class PaymentRequest {

    private String invoiceId;
    private BigDecimal amount;          // null = pay everything that is outstanding
    private PaymentMethodType method;
    private String policyId;            // only for insurance
    private String cardToken;           // only for card / bank transfer

    public PaymentRequest(String invoiceId, BigDecimal amount, PaymentMethodType method,
                          String policyId, String cardToken) {
        this.invoiceId = invoiceId;
        this.amount = amount;
        this.method = method;
        this.policyId = policyId;
        this.cardToken = cardToken;
    }

    /** Basic checks only - checks against the invoice are done in PaymentSystem. */
    public boolean isValid() {
        if (invoiceId == null || invoiceId.isEmpty() || method == null) {
            return false;
        }
        if (amount != null && amount.signum() <= 0) {
            return false;
        }
        if (method == PaymentMethodType.INSURANCE) {
            return policyId != null && !policyId.isEmpty();
        }
        return cardToken != null && !cardToken.isEmpty();
    }

    public String getInvoiceId() { return invoiceId; }
    public BigDecimal getAmount() { return amount; }
    public PaymentMethodType getMethod() { return method; }
    public String getPolicyId() { return policyId; }
    public String getCardToken() { return cardToken; }
}
