package lhm.treatment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A course of treatment for one client, made up of one or more charges. */
public class TreatmentCourse {

    private String courseId;
    private LocalDate startDate;
    private LocalDate completionDate;
    private BigDecimal estimatedCost = BigDecimal.ZERO;
    private BigDecimal finalCost;
    private BigDecimal restartFee = BigDecimal.ZERO;
    private BigDecimal externalCharges = BigDecimal.ZERO;   // services bought in from other hospitals
    private boolean isRestarted = false;

    private List<TreatmentCharge> charges = new ArrayList<>();

    public TreatmentCourse(String courseId, LocalDate startDate) {
        this.courseId = courseId;
        this.startDate = startDate;
    }

    public void addCharge(TreatmentCharge charge) {
        charges.add(charge);
    }

    public List<TreatmentCharge> getCharges() {
        return Collections.unmodifiableList(charges);
    }

    public BigDecimal calculateTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (TreatmentCharge c : charges) {
            total = total.add(c.calculateAmount());
        }
        return total;
    }

    /** Restarting an existing course adds a fee (case study). */
    public void restart(BigDecimal fee) {
        isRestarted = true;
        restartFee = fee;
    }

    public void addExternalCharges(BigDecimal amount) {
        externalCharges = externalCharges.add(amount);
    }

    public void complete(BigDecimal finalCost) {
        this.finalCost = finalCost;
        this.completionDate = LocalDate.now();
    }

    public String getCourseId() { return courseId; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getCompletionDate() { return completionDate; }
    public BigDecimal getEstimatedCost() { return estimatedCost; }
    public void setEstimatedCost(BigDecimal estimatedCost) { this.estimatedCost = estimatedCost; }
    public BigDecimal getFinalCost() { return finalCost; }
    public BigDecimal getRestartFee() { return restartFee; }
    public BigDecimal getExternalCharges() { return externalCharges; }
    public boolean isRestarted() { return isRestarted; }
}
