package lhm.treatment;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import lhm.billing.Invoice;
import lhm.payment.PaymentResult;
import lhm.processing.PaymentProcessor;

public class TreatmentChargeManagement implements ITreatmentCharge {

    private Map<String, TreatmentCourse> courses = new HashMap<>();

    @Override
    public void addCourse(TreatmentCourse course) {
        courses.put(course.getCourseId(), course);
    }

    @Override
    public TreatmentCourse findCourse(String courseId) {
        return courses.get(courseId);
    }

    @Override
    public List<TreatmentCharge> getCharges(String courseId) {
        TreatmentCourse course = findCourse(courseId);
        if (course == null) {
            return new ArrayList<>();
        }
        return course.getCharges();
    }

    @Override
    public void assignProcessor(String chargeId, PaymentProcessor processor) {
        findCharge(chargeId).setProcessor(processor);
    }

    @Override
    public PaymentResult settleCharge(String chargeId, Invoice invoice, BigDecimal limit) {
        return findCharge(chargeId).settle(invoice, limit);
    }

    private TreatmentCharge findCharge(String chargeId) {
        for (TreatmentCourse course : courses.values()) {
            for (TreatmentCharge charge : course.getCharges()) {
                if (charge.getChargeId().equals(chargeId)) {
                    return charge;
                }
            }
        }
        throw new IllegalArgumentException("Unknown charge " + chargeId);
    }
}
