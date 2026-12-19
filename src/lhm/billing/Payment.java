package lhm.billing;

import java.math.BigDecimal;
import java.time.LocalDate;

import lhm.processing.PaymentMethodType;

/**
 * One payment (or insurance settlement) recorded against an invoice.
 * Failed attempts are recorded too, so there is a history of what happened.
 */
public class Payment {

    private static int nextNumber = 1;

    private String paymentId;
    private BigDecimal amount;
    private LocalDate paymentDate;
    private PaymentMethodType method;
    private PaymentStatus status;
    private String transactionRef;
    private String failureReason;

    public Payment(BigDecimal amount, PaymentMethodType method) {
        this.paymentId = "PAY-" + nextNumber++;
        this.amount = amount;
        this.method = method;
        this.paymentDate = LocalDate.now();
        this.status = PaymentStatus.PENDING;
    }

    public void confirm(String ref) {
        this.transactionRef = ref;
        this.status = PaymentStatus.AUTHORISED;
    }

    public void markFailed(String reason) {
        this.failureReason = reason;
        this.status = PaymentStatus.DECLINED;
    }

    public boolean isAuthorised() {
        return status == PaymentStatus.AUTHORISED;
    }

    public String getPaymentId() { return paymentId; }
    public BigDecimal getAmount() { return amount; }
    public LocalDate getPaymentDate() { return paymentDate; }
    public PaymentMethodType getMethod() { return method; }
    public PaymentStatus getStatus() { return status; }
    public String getTransactionRef() { return transactionRef; }
    public String getFailureReason() { return failureReason; }

    @Override
    public String toString() {
        return paymentId + " " + method + " GBP " + amount + " " + status
                + (transactionRef != null ? " (" + transactionRef + ")" : "")
                + (failureReason != null ? " - " + failureReason : "");
    }
}
