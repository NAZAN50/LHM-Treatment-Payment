package lhm.treatment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** Operations. Price = base fee + theatre time + surgeon's fee. */
public class SurgeryCharge extends TreatmentCharge {

    private static final BigDecimal THEATRE_RATE_PER_HOUR = new BigDecimal("350.00");

    private String procedureCode;
    private BigDecimal theatreHours;
    private BigDecimal surgeonFee;

    public SurgeryCharge(String chargeId, String procedureCode, BigDecimal baseFee,
                         BigDecimal theatreHours, BigDecimal surgeonFee, LocalDate date) {
        super(chargeId, "Surgery " + procedureCode, baseFee, date);
        this.procedureCode = procedureCode;
        this.theatreHours = theatreHours;
        this.surgeonFee = surgeonFee;
    }

    @Override
    public BigDecimal calculateAmount() {
        BigDecimal theatre = THEATRE_RATE_PER_HOUR.multiply(theatreHours);
        return baseAmount.add(theatre).add(surgeonFee).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public String getChargeType() {
        return "SURGERY";
    }

    public String getProcedureCode() { return procedureCode; }
}
