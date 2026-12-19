package lhm.insurance;

import java.util.List;

/** Provided interface of the Insurance Management component. */
public interface IInsurance {

    void addPolicy(InsurancePolicy policy);

    InsurancePolicy findPolicy(String policyNumber);

    boolean verifyPolicy(String policyNumber);

    InsuranceClaim submitClaim(InsuranceClaim claim);

    List<InsuranceClaim> getClaims(String invoiceId);
}
