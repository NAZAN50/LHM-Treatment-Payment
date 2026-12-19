package lhm.insurance;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Stand-in for an external insurer's claims system.
 * Rule used here: the insurer pays a fixed share (payoutRate) of each covered
 * charge, up to whatever is left of the policy's coverage limit.
 */
public class InsuranceProvider {

    private String providerId;
    private String name;
    private String claimsEndpoint;
    private BigDecimal payoutRate;   // e.g. 0.80 = pays 80%

    public InsuranceProvider(String providerId, String name, String claimsEndpoint, BigDecimal payoutRate) {
        this.providerId = providerId;
        this.name = name;
        this.claimsEndpoint = claimsEndpoint;
        this.payoutRate = payoutRate;
    }

    public InsuranceClaim assessClaim(InsuranceClaim claim) {
        InsurancePolicy policy = claim.getPolicy();

        if (!policy.isActive()) {
            claim.reject("policy expired on " + policy.getExpiryDate());
            return claim;
        }
        if (!policy.covers(claim.getChargeType())) {
            claim.reject(claim.getChargeType() + " is not covered");
            return claim;
        }

        BigDecimal approved = claim.getClaimedAmount().multiply(payoutRate).setScale(2, RoundingMode.HALF_UP);
        if (approved.compareTo(policy.getRemainingCover()) > 0) {
            approved = policy.getRemainingCover();
        }
        if (approved.signum() <= 0) {
            claim.reject("coverage limit reached");
            return claim;
        }

        BigDecimal surcharge = claim.getClaimedAmount().multiply(policy.getSurchargeRate())
                .setScale(2, RoundingMode.HALF_UP);
        policy.useCover(approved);
        claim.approve(approved, surcharge);
        return claim;
    }

    public String getProviderId() { return providerId; }
    public String getName() { return name; }
    public String getClaimsEndpoint() { return claimsEndpoint; }
}
