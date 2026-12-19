package lhm.treatment;

import java.math.BigDecimal;
import java.util.List;

import lhm.billing.Invoice;
import lhm.payment.PaymentResult;
import lhm.processing.PaymentProcessor;

/** Provided interface of the Treatment Charge Management component. */
public interface ITreatmentCharge {

    void addCourse(TreatmentCourse course);

    TreatmentCourse findCourse(String courseId);

    List<TreatmentCharge> getCharges(String courseId);

    void assignProcessor(String chargeId, PaymentProcessor processor);

    PaymentResult settleCharge(String chargeId, Invoice invoice, BigDecimal limit);
}
