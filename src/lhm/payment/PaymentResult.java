package lhm.payment;

import java.math.BigDecimal;

import lhm.billing.PaymentStatus;

/** What comes back from any payment step (gateway, insurer or the whole use case). */
public class PaymentResult {

    private boolean success;
    private String paymentId;          // transaction ref, claim id or payment record id
    private BigDecimal amountSettled;
    private String message;
    private PaymentStatus status;

    private PaymentResult(boolean success, String paymentId, BigDecimal amountSettled,
                          String message, PaymentStatus status) {
        this.success = success;
        this.paymentId = paymentId;
        this.amountSettled = amountSettled;
        this.message = message;
        this.status = status;
    }

    public static PaymentResult ok(String paymentId, BigDecimal amountSettled, String message) {
        return new PaymentResult(true, paymentId, amountSettled, message, PaymentStatus.AUTHORISED);
    }

    public static PaymentResult declined(String message) {
        return new PaymentResult(false, null, BigDecimal.ZERO, message, PaymentStatus.DECLINED);
    }

    public static PaymentResult timeout() {
        return new PaymentResult(false, null, BigDecimal.ZERO, "Gateway did not respond", PaymentStatus.PENDING);
    }

    public boolean isSuccess() { return success; }
    public boolean isTimeout() { return status == PaymentStatus.PENDING; }
    public String getPaymentId() { return paymentId; }
    public BigDecimal getAmountSettled() { return amountSettled; }
    public String getMessage() { return message; }
    public PaymentStatus getStatus() { return status; }
}
