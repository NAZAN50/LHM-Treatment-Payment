package lhm.billing;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import lhm.treatment.TreatmentCharge;

/**
 * The bill for a treatment course. It lists the charges, any extra fees
 * (restart fee, other hospitals, insurance surcharges) and the payments made.
 */
public class Invoice {

    private String invoiceId;
    private String courseId;
    private LocalDate issueDate;
    private LocalDate dueDate;
    private BigDecimal surcharges = BigDecimal.ZERO;
    private InvoiceStatus status = InvoiceStatus.ISSUED;

    private List<TreatmentCharge> charges = new ArrayList<>();
    private List<Payment> payments = new ArrayList<>();

    public Invoice(String invoiceId, String courseId, List<TreatmentCharge> charges) {
        this.invoiceId = invoiceId;
        this.courseId = courseId;
        this.charges.addAll(charges);
        this.issueDate = LocalDate.now();
        this.dueDate = issueDate.plusDays(30);
    }

    public BigDecimal calculateTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (TreatmentCharge charge : charges) {
            total = total.add(charge.calculateAmount());
        }
        return total.add(surcharges);
    }

    public BigDecimal getOutstandingBalance() {
        BigDecimal paid = BigDecimal.ZERO;
        for (Payment p : payments) {
            if (p.isAuthorised()) {
                paid = paid.add(p.getAmount());
            }
        }
        return calculateTotal().subtract(paid);
    }

    /**
     * The part of the balance that does not belong to any single charge,
     * e.g. the restart fee or an insurance surcharge.
     */
    public BigDecimal getExtraFeesOutstanding() {
        BigDecimal leftOnCharges = BigDecimal.ZERO;
        for (TreatmentCharge charge : charges) {
            leftOnCharges = leftOnCharges.add(charge.getOutstandingAmount());
        }
        BigDecimal extra = getOutstandingBalance().subtract(leftOnCharges);
        return extra.signum() > 0 ? extra : BigDecimal.ZERO;
    }

    public void recordPayment(Payment p) {
        payments.add(p);
    }

    public void applySurcharge(BigDecimal amount) {
        if (amount != null && amount.signum() > 0) {
            surcharges = surcharges.add(amount);
        }
    }

    public void updateStatus(InvoiceStatus newStatus) {
        this.status = newStatus;
    }

    public String getInvoiceId() { return invoiceId; }
    public String getCourseId() { return courseId; }
    public LocalDate getIssueDate() { return issueDate; }
    public LocalDate getDueDate() { return dueDate; }
    public BigDecimal getSurcharges() { return surcharges; }
    public InvoiceStatus getStatus() { return status; }
    public List<TreatmentCharge> getCharges() { return Collections.unmodifiableList(charges); }
    public List<Payment> getPayments() { return Collections.unmodifiableList(payments); }
}
