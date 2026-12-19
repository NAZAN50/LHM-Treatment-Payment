package lhm.people;

import java.math.BigDecimal;

import lhm.treatment.TreatmentCourse;

public class Practitioner extends Person {

    private String staffId;
    private String specialism;

    public Practitioner(String personId, String name, String email, String phone, String staffId, String specialism) {
        super(personId, name, email, phone);
        this.staffId = staffId;
        this.specialism = specialism;
    }

    /** The contact practitioner estimates the cost at the start of the course. */
    public BigDecimal estimateCost(TreatmentCourse course) {
        BigDecimal estimate = course.calculateTotal();
        course.setEstimatedCost(estimate);
        return estimate;
    }

    /** ...and records the final cost when the treatment ends. */
    public void recordFinalCost(TreatmentCourse course, BigDecimal cost) {
        course.complete(cost);
    }

    public String getStaffId() { return staffId; }
    public String getSpecialism() { return specialism; }
}
