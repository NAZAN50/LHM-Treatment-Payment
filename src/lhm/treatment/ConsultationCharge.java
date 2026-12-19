package lhm.treatment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** Consultations and check-ups. baseAmount is the fee for a 30 minute slot. */
public class ConsultationCharge extends TreatmentCharge {

    private String consultationType;
    private int durationMins;

    public ConsultationCharge(String chargeId, String consultationType, int durationMins,
                              BigDecimal feePer30Mins, LocalDate date) {
        super(chargeId, consultationType + " consultation (" + durationMins + " min)", feePer30Mins, date);
        this.consultationType = consultationType;
        this.durationMins = durationMins;
    }

    @Override
    public BigDecimal calculateAmount() {
        return baseAmount.multiply(BigDecimal.valueOf(durationMins))
                .divide(BigDecimal.valueOf(30), 2, RoundingMode.HALF_UP);
    }

    @Override
    public String getChargeType() {
        return "CONSULTATION";
    }

    public String getConsultationType() { return consultationType; }
    public int getDurationMins() { return durationMins; }
}
