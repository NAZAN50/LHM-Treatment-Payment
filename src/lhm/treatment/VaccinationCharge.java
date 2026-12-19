package lhm.treatment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** Vaccinations. baseAmount is the price of one dose. */
public class VaccinationCharge extends TreatmentCharge {

    private String vaccineName;
    private int doses;

    public VaccinationCharge(String chargeId, String vaccineName, int doses, BigDecimal pricePerDose, LocalDate date) {
        super(chargeId, vaccineName + " vaccine x" + doses, pricePerDose, date);
        this.vaccineName = vaccineName;
        this.doses = doses;
    }

    @Override
    public BigDecimal calculateAmount() {
        return baseAmount.multiply(BigDecimal.valueOf(doses)).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public String getChargeType() {
        return "VACCINATION";
    }

    public String getVaccineName() { return vaccineName; }
}
