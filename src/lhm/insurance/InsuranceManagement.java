package lhm.insurance;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class InsuranceManagement implements IInsurance {

    private Map<String, InsurancePolicy> policies = new HashMap<>();
    private List<InsuranceClaim> claims = new ArrayList<>();

    @Override
    public void addPolicy(InsurancePolicy policy) {
        policies.put(policy.getPolicyNumber(), policy);
    }

    @Override
    public InsurancePolicy findPolicy(String policyNumber) {
        return policies.get(policyNumber);
    }

    @Override
    public boolean verifyPolicy(String policyNumber) {
        InsurancePolicy policy = findPolicy(policyNumber);
        return policy != null && policy.isActive();
    }

    @Override
    public InsuranceClaim submitClaim(InsuranceClaim claim) {
        // send the claim to the insurer that issued the policy
        InsuranceProvider insurer = claim.getPolicy().getProvider();
        insurer.assessClaim(claim);
        claims.add(claim);
        return claim;
    }

    @Override
    public List<InsuranceClaim> getClaims(String invoiceId) {
        List<InsuranceClaim> result = new ArrayList<>();
        for (InsuranceClaim c : claims) {
            if (c.getInvoiceId().equals(invoiceId)) {
                result.add(c);
            }
        }
        return result;
    }
}
