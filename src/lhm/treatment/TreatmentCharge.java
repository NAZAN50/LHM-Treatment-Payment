package lhm.treatment;

import java.math.BigDecimal;
import java.time.LocalDate;

import lhm.billing.Invoice;
import lhm.payment.PaymentResult;
import lhm.processing.PaymentProcessor;

/**
 * Bridge pattern - the "Abstraction".
 *
 * A charge knows WHAT is being charged (each subclass calculates its own amount)
 * but not HOW it is paid. That part is handed to the PaymentProcessor it holds,
 * so the same charge can be settled by the patient or by an insurer.
 */
public abstract class TreatmentCharge {

    protected String chargeId;
    protected String description;
    protected BigDecimal baseAmount;
    protected LocalDate serviceDate;
    protected PaymentProcessor processor;   // the bridge to the settlement side

    private BigDecimal amountSettled = BigDecimal.ZERO;

    protected TreatmentCharge(String chargeId, String description, BigDecimal baseAmount, LocalDate serviceDate) {
        this.chargeId = chargeId;
        this.description = description;
        this.baseAmount = baseAmount;
        this.serviceDate = serviceDate;
    }

    /** Each type of charge works out its own price. */
    public abstract BigDecimal calculateAmount();

    /** Short code the insurer uses to check cover, e.g. "SURGERY". */
    public abstract String getChargeType();

    public void setProcessor(PaymentProcessor processor) {
        this.processor = processor;
    }

    public PaymentResult settle(Invoice invoice) {
        return settle(invoice, null);
    }

    /**
     * Settles what is still owed on this charge (or at most 'limit' if the client
     * is only paying part of the bill).
     */
    public PaymentResult settle(Invoice invoice, BigDecimal limit) {
        if (processor == null) {
            throw new IllegalStateException("No payment processor set for charge " + chargeId);
        }

        BigDecimal amount = getOutstandingAmount();
        if (limit != null && limit.compareTo(amount) < 0) {
            amount = limit;
        }
        if (amount.signum() <= 0) {
            return PaymentResult.ok(null, BigDecimal.ZERO, "Nothing left to pay on " + chargeId);
        }

        PaymentResult result = processor.processPayment(invoice, amount);
        if (result.isSuccess()) {
            amountSettled = amountSettled.add(result.getAmountSettled());
        }
        return result;
    }

    public BigDecimal getOutstandingAmount() {
        return calculateAmount().subtract(amountSettled);
    }

    public boolean isPaid() {
        return getOutstandingAmount().signum() <= 0;
    }

    public String getChargeId() { return chargeId; }
    public String getDescription() { return description; }
    public LocalDate getServiceDate() { return serviceDate; }
    public PaymentProcessor getProcessor() { return processor; }
}
