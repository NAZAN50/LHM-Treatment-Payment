package lhm.insurance;

import java.math.BigDecimal;

public class InsuranceClaim {

    private static int nextNumber = 1;

    private String claimId;
    private String invoiceId;
    private InsurancePolicy policy;
    private String chargeType;
    private BigDecimal claimedAmount;
    private BigDecimal approvedAmount = BigDecimal.ZERO;
    private BigDecimal surcharge = BigDecimal.ZERO;
    private String decision = "PENDING";
    private String decisionReason = "";

    public InsuranceClaim(String invoiceId, InsurancePolicy policy, String chargeType, BigDecimal claimedAmount) {
        this.claimId = "CLM-" + nextNumber++;
        this.invoiceId = invoiceId;
        this.policy = policy;
        this.chargeType = chargeType;
        this.claimedAmount = claimedAmount;
    }

    public void approve(BigDecimal approved, BigDecimal surcharge) {
        this.approvedAmount = approved;
        this.surcharge = surcharge;
        this.decision = approved.compareTo(claimedAmount) < 0 ? "PARTIAL" : "APPROVED";
        this.decisionReason = "covered by policy " + policy.getPolicyNumber();
    }

    public void reject(String reason) {
        this.approvedAmount = BigDecimal.ZERO;
        this.decision = "REJECTED";
        this.decisionReason = reason;
    }

    public boolean isApproved() {
        return !decision.equals("REJECTED") && approvedAmount.signum() > 0;
    }

    public BigDecimal getUncoveredAmount() {
        return claimedAmount.subtract(approvedAmount);
    }

    public String getClaimId() { return claimId; }
    public String getInvoiceId() { return invoiceId; }
    public InsurancePolicy getPolicy() { return policy; }
    public String getChargeType() { return chargeType; }
    public BigDecimal getClaimedAmount() { return claimedAmount; }
    public BigDecimal getApprovedAmount() { return approvedAmount; }
    public BigDecimal getSurcharge() { return surcharge; }
    public String getDecision() { return decision; }
    public String getDecisionReason() { return decisionReason; }

    @Override
    public String toString() {
        return claimId + " " + chargeType + " claimed GBP " + claimedAmount + " -> " + decision
                + " (approved GBP " + approvedAmount + ", surcharge GBP " + surcharge + ")";
    }
}
