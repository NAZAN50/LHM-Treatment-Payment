package lhm.ocl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import lhm.billing.Invoice;
import lhm.billing.InvoiceStatus;
import lhm.billing.Payment;
import lhm.insurance.InsuranceClaim;
import lhm.insurance.InsurancePolicy;
import lhm.treatment.ConsultationCharge;
import lhm.treatment.TreatmentCharge;
import lhm.treatment.TreatmentCourse;

/**
 * The OCL invariants from Task 2 of the report, written as Java.
 *
 * Each method takes one object (the OCL "context") and returns the names of the
 * invariants that do not hold for it. An empty list means every rule holds.
 * The domain classes were not changed to add these checks: everything is read
 * through their public methods, so the rules can be checked from the outside
 * by CheckedPaymentSystem and by the tests.
 */
public final class OclConstraints {

    private OclConstraints() {
    }

    /** context Invoice inv ... */
    public static List<String> checkInvoice(Invoice invoice) {
        List<String> broken = new ArrayList<>();
        BigDecimal balance = invoice.getOutstandingBalance();
        BigDecimal paid = amountPaid(invoice);

        // inv AtLeastOneCharge: self.charges->notEmpty()            (multiplicity 1..*)
        if (invoice.getCharges().isEmpty()) {
            broken.add("AtLeastOneCharge");
        }
        // inv BalanceNotNegative: self.getOutstandingBalance() >= 0
        if (balance.signum() < 0) {
            broken.add("BalanceNotNegative");
        }
        // inv SurchargesNotNegative: self.surcharges >= 0
        if (invoice.getSurcharges().signum() < 0) {
            broken.add("SurchargesNotNegative");
        }
        // inv StatusMatchesBalance
        if (!statusMatchesBalance(invoice.getStatus(), balance, paid)) {
            broken.add("StatusMatchesBalance");
        }
        // inv UniquePaymentIds: self.payments->isUnique(p | p.paymentId)
        Set<String> ids = new HashSet<>();
        for (Payment p : invoice.getPayments()) {
            if (!ids.add(p.getPaymentId())) {
                broken.add("UniquePaymentIds");
                break;
            }
        }
        // inv DueNotBeforeIssue: self.dueDate >= self.issueDate
        if (invoice.getDueDate().isBefore(invoice.getIssueDate())) {
            broken.add("DueNotBeforeIssue");
        }
        // navigation Invoice -> TreatmentCharge: every charge must also hold its own invariants
        for (TreatmentCharge c : invoice.getCharges()) {
            broken.addAll(checkCharge(c));
        }
        return broken;
    }

    /** context TreatmentCharge inv ... */
    public static List<String> checkCharge(TreatmentCharge charge) {
        List<String> broken = new ArrayList<>();
        BigDecimal amount = charge.calculateAmount();
        BigDecimal outstanding = charge.getOutstandingAmount();

        // inv AmountPositive: self.calculateAmount() > 0
        if (amount.signum() <= 0) {
            broken.add("AmountPositive");
        }
        // inv NotOverSettled: self.getOutstandingAmount() >= 0
        if (outstanding.signum() < 0) {
            broken.add("NotOverSettled");
        }
        // inv SettledNotNegative: self.getOutstandingAmount() <= self.calculateAmount()
        if (outstanding.compareTo(amount) > 0) {
            broken.add("SettledNotNegative");
        }
        // inv ConsultationLength (ConsultationCharge only): durationMins between 1 and 240
        if (charge instanceof ConsultationCharge) {
            int mins = ((ConsultationCharge) charge).getDurationMins();
            if (mins < 1 || mins > 240) {
                broken.add("ConsultationLength");
            }
        }
        return broken;
    }

    /** context TreatmentCourse inv ... */
    public static List<String> checkCourse(TreatmentCourse course) {
        List<String> broken = new ArrayList<>();
        // inv RestartFeeConsistent: self.isRestarted implies self.restartFee > 0
        if (course.isRestarted() && (course.getRestartFee() == null || course.getRestartFee().signum() <= 0)) {
            broken.add("RestartFeeConsistent");
        }
        // inv ExternalChargesNotNegative: self.externalCharges >= 0
        if (course.getExternalCharges().signum() < 0) {
            broken.add("ExternalChargesNotNegative");
        }
        // inv CostedCourseHasCharges: self.finalCost->notEmpty() implies self.charges->notEmpty()
        if (course.getFinalCost() != null && course.getCharges().isEmpty()) {
            broken.add("CostedCourseHasCharges");
        }
        // inv CompletionAfterStart
        if (course.getCompletionDate() != null && course.getCompletionDate().isBefore(course.getStartDate())) {
            broken.add("CompletionAfterStart");
        }
        return broken;
    }

    /** context InsurancePolicy inv ... */
    public static List<String> checkPolicy(InsurancePolicy policy) {
        List<String> broken = new ArrayList<>();
        // inv WithinCoverageLimit: coverUsed <= coverageLimit, i.e. remaining cover >= 0
        if (policy.getRemainingCover().signum() < 0) {
            broken.add("WithinCoverageLimit");
        }
        // inv SurchargeRateRange: self.surchargeRate >= 0 and self.surchargeRate <= 1
        BigDecimal rate = policy.getSurchargeRate();
        if (rate.signum() < 0 || rate.compareTo(BigDecimal.ONE) > 0) {
            broken.add("SurchargeRateRange");
        }
        return broken;
    }

    /** context InsuranceClaim inv ... */
    public static List<String> checkClaim(InsuranceClaim claim) {
        List<String> broken = new ArrayList<>();
        // inv ApprovedWithinClaim: self.approvedAmount <= self.claimedAmount
        if (claim.getApprovedAmount().compareTo(claim.getClaimedAmount()) > 0) {
            broken.add("ApprovedWithinClaim");
        }
        // inv RejectedPaysNothing: self.decision = 'REJECTED' implies self.approvedAmount = 0
        if ("REJECTED".equals(claim.getDecision()) && claim.getApprovedAmount().signum() != 0) {
            broken.add("RejectedPaysNothing");
        }
        if (claim.isApproved()) {
            // inv ApprovedOnlyIfCovered: approved implies self.policy.covers(self.chargeType)
            if (!claim.getPolicy().covers(claim.getChargeType())) {
                broken.add("ApprovedOnlyIfCovered");
            }
            // inv SurchargeFromPolicyRate (navigation claim -> policy)
            BigDecimal expected = claim.getClaimedAmount().multiply(claim.getPolicy().getSurchargeRate())
                    .setScale(2, RoundingMode.HALF_UP);
            if (claim.getSurcharge().compareTo(expected) != 0) {
                broken.add("SurchargeFromPolicyRate");
            }
        }
        return broken;
    }

    /** Throws if any rule in the list is broken; used for invariants after an operation. */
    public static void requireNone(List<String> broken, String context) {
        if (!broken.isEmpty()) {
            throw new OclViolationException(broken.get(0), context + " breaks " + broken);
        }
    }

    /** OCL: self.payments->select(p | p.status = AUTHORISED).amount->sum() */
    public static BigDecimal amountPaid(Invoice invoice) {
        BigDecimal paid = BigDecimal.ZERO;
        for (Payment p : invoice.getPayments()) {
            if (p.isAuthorised()) {
                paid = paid.add(p.getAmount());
            }
        }
        return paid;
    }

    private static boolean statusMatchesBalance(InvoiceStatus status, BigDecimal balance, BigDecimal paid) {
        switch (status) {
            case PAID:
                return balance.signum() <= 0;
            case PARTIALLY_PAID:
                return balance.signum() > 0 && paid.signum() > 0;
            case ISSUED:
                return paid.signum() == 0;
            default:
                return true;   // CANCELLED
        }
    }
}
