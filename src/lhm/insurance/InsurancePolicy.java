package lhm.insurance;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

public class InsurancePolicy {

    private String policyNumber;
    private InsuranceProvider provider;
    private BigDecimal coverageLimit;
    private BigDecimal surchargeRate;      // e.g. 0.02 = 2% of each claim
    private LocalDate expiryDate;
    private Set<String> coveredTypes = new HashSet<>();
    private BigDecimal coverUsed = BigDecimal.ZERO;

    public InsurancePolicy(String policyNumber, InsuranceProvider provider, BigDecimal coverageLimit,
                           BigDecimal surchargeRate, LocalDate expiryDate, String... coveredTypes) {
        this.policyNumber = policyNumber;
        this.provider = provider;
        this.coverageLimit = coverageLimit;
        this.surchargeRate = surchargeRate;
        this.expiryDate = expiryDate;
        for (String type : coveredTypes) {
            this.coveredTypes.add(type);
        }
    }

    public boolean isActive() {
        return !LocalDate.now().isAfter(expiryDate);
    }

    public boolean covers(String chargeType) {
        return coveredTypes.contains(chargeType);
    }

    public BigDecimal getRemainingCover() {
        return coverageLimit.subtract(coverUsed);
    }

    public void useCover(BigDecimal amount) {
        coverUsed = coverUsed.add(amount);
    }

    public String getPolicyNumber() { return policyNumber; }
    public InsuranceProvider getProvider() { return provider; }
    public BigDecimal getCoverageLimit() { return coverageLimit; }
    public BigDecimal getSurchargeRate() { return surchargeRate; }
    public LocalDate getExpiryDate() { return expiryDate; }
}
