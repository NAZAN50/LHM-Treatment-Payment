package lhm.treatment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** Medicines and tablets. baseAmount is the dispensing fee. */
public class MedicineCharge extends TreatmentCharge {

    private String medicineName;
    private int quantity;
    private BigDecimal unitPrice;

    public MedicineCharge(String chargeId, String medicineName, int quantity, BigDecimal unitPrice,
                          BigDecimal dispensingFee, LocalDate date) {
        super(chargeId, medicineName + " x" + quantity, dispensingFee, date);
        this.medicineName = medicineName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    @Override
    public BigDecimal calculateAmount() {
        return baseAmount.add(unitPrice.multiply(BigDecimal.valueOf(quantity))).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public String getChargeType() {
        return "MEDICINE";
    }

    public String getMedicineName() { return medicineName; }
}
