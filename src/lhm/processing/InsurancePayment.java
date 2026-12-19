package lhm.processing;

import java.math.BigDecimal;

import lhm.billing.Invoice;
import lhm.insurance.IInsurance;
import lhm.insurance.InsuranceClaim;
import lhm.insurance.InsurancePolicy;
import lhm.payment.PaymentResult;

/** Bridge pattern - Concrete Implementor B: the charge is claimed from the client's insurer. */
public class InsurancePayment implements PaymentProcessor {

    private InsurancePolicy policy;
    private IInsurance insurance;
    private String chargeType;

    public InsurancePayment(InsurancePolicy policy, IInsurance insurance, String chargeType) {
        this.policy = policy;
        this.insurance = insurance;
        this.chargeType = chargeType;
    }

    @Override
    public PaymentResult processPayment(Invoice invoice, BigDecimal amount) {
        InsuranceClaim claim = buildClaim(invoice, amount);
        insurance.submitClaim(claim);

        if (!claim.isApproved()) {
            return PaymentResult.declined("Claim " + claim.getClaimId() + " rejected - " + claim.getDecisionReason());
        }

        // the policy surcharge is added to the bill and paid by the client
        invoice.applySurcharge(claim.getSurcharge());
        return PaymentResult.ok(claim.getClaimId(), claim.getApprovedAmount(),
                "Insurer approved GBP " + claim.getApprovedAmount() + " of " + amount);
    }

    private InsuranceClaim buildClaim(Invoice invoice, BigDecimal amount) {
        return new InsuranceClaim(invoice.getInvoiceId(), policy, chargeType, amount);
    }

    @Override
    public String getMethodName() {
        return "Insurance (" + policy.getPolicyNumber() + ")";
    }
}
