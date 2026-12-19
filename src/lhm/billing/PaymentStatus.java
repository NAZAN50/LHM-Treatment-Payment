package lhm.billing;

public enum PaymentStatus {
    PENDING,      // also used when the gateway did not answer in time
    AUTHORISED,
    DECLINED,
    REFUNDED
}
