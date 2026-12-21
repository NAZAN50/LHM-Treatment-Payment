package lhm.ocl;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

import lhm.billing.IBilling;
import lhm.billing.Invoice;
import lhm.billing.InvoiceStatus;
import lhm.billing.PaymentStatus;
import lhm.insurance.IInsurance;
import lhm.insurance.InsuranceClaim;
import lhm.payment.IPaymentManagement;
import lhm.payment.PaymentRequest;
import lhm.payment.PaymentResult;
import lhm.processing.PaymentMethodType;

/**
 * Enforces the OCL pre- and post-conditions of the system operations at run time.
 *
 * It is a Decorator: it implements the same provided interface as PaymentSystem
 * (IPaymentManagement), checks the pre-conditions, passes the call on to the real
 * PaymentSystem, then checks the post-conditions and the Invoice invariants.
 * Because it sits in front of the interface, none of the existing component
 * classes had to change, and PaymentUI could use it instead of PaymentSystem.
 */
public class CheckedPaymentSystem implements IPaymentManagement {

    private final IPaymentManagement inner;
    private final IBilling billing;
    private final IInsurance insurance;
    private final Set<String> billedCourses = new HashSet<>();

    public CheckedPaymentSystem(IPaymentManagement inner, IBilling billing, IInsurance insurance) {
        this.inner = inner;
        this.billing = billing;
        this.insurance = insurance;
    }

    @Override
    public Invoice getInvoice(String invoiceId) {
        return inner.getInvoice(invoiceId);
    }

    /**
     * context PaymentSystem::generateInvoice(courseId : String) : Invoice
     * pre  ChargeBilledOnce: no earlier invoice for this course (multiplicity 0..1)
     * post InvoiceIssued: result.status = InvoiceStatus::ISSUED and Invoice invariants hold
     */
    @Override
    public Invoice generateInvoice(String courseId) {
        require(!billedCourses.contains(courseId), "ChargeBilledOnce",
                "course " + courseId + " has already been invoiced");
        Invoice result = inner.generateInvoice(courseId);
        billedCourses.add(courseId);
        ensure(result != null && result.getStatus() == InvoiceStatus.ISSUED, "InvoiceIssued",
                "a new invoice must start as ISSUED");
        OclConstraints.requireNone(OclConstraints.checkInvoice(result), result.getInvoiceId());
        return result;
    }

    @Override
    public BigDecimal getOutstandingBalance(String invoiceId) {
        return inner.getOutstandingBalance(invoiceId);
    }

    /**
     * context PaymentSystem::processTreatmentPayment(request : PaymentRequest) : PaymentResult
     * pre  RequestComplete, InvoiceExists, InvoiceOpen, NoOverpayment, PolicyActive
     * post MinimalGuarantee, BalanceAfterPayment, NoPaymentRemoved + Invoice invariants
     */
    @Override
    public PaymentResult processTreatmentPayment(PaymentRequest request) {
        Invoice invoice = checkPreconditions(request);

        BigDecimal balanceBefore = invoice.getOutstandingBalance();
        BigDecimal surchargesBefore = invoice.getSurcharges();
        int paymentsBefore = invoice.getPayments().size();

        PaymentResult result = inner.processTreatmentPayment(request);

        BigDecimal balanceAfter = invoice.getOutstandingBalance();
        BigDecimal newSurcharges = invoice.getSurcharges().subtract(surchargesBefore);
        ensure(result.isSuccess() || balanceAfter.compareTo(balanceBefore) == 0, "MinimalGuarantee",
                "a failed payment must leave the balance unchanged");
        ensure(!result.isSuccess()
                        || balanceAfter.compareTo(balanceBefore.subtract(result.getAmountSettled()).add(newSurcharges)) == 0,
                "BalanceAfterPayment", "balance is not balance@pre - amountSettled + new surcharges");
        ensure(invoice.getPayments().size() >= paymentsBefore, "NoPaymentRemoved",
                "payment records must never disappear");
        OclConstraints.requireNone(OclConstraints.checkInvoice(invoice), invoice.getInvoiceId());
        return result;
    }

    /** Same pre-conditions as processTreatmentPayment, for the insurance route. */
    @Override
    public InsuranceClaim submitInsuranceClaim(String invoiceId, String policyId) {
        checkPreconditions(new PaymentRequest(invoiceId, null, PaymentMethodType.INSURANCE, policyId, null));
        InsuranceClaim claim = inner.submitInsuranceClaim(invoiceId, policyId);
        if (claim != null) {
            OclConstraints.requireNone(OclConstraints.checkClaim(claim), claim.getClaimId());
            OclConstraints.requireNone(OclConstraints.checkPolicy(claim.getPolicy()), policyId);
        }
        return claim;
    }

    @Override
    public PaymentStatus checkPaymentStatus(String paymentId) {
        return inner.checkPaymentStatus(paymentId);
    }

    @Override
    public String issueReceipt(String paymentId) {
        return inner.issueReceipt(paymentId);
    }

    private Invoice checkPreconditions(PaymentRequest request) {
        require(request != null && request.isValid(), "RequestComplete", "the request is missing details");
        Invoice invoice = billing.findInvoice(request.getInvoiceId());
        require(invoice != null, "InvoiceExists", "unknown invoice " + request.getInvoiceId());
        require(invoice.getStatus() == InvoiceStatus.ISSUED || invoice.getStatus() == InvoiceStatus.PARTIALLY_PAID,
                "InvoiceOpen", invoice.getInvoiceId() + " is " + invoice.getStatus());
        require(request.getAmount() == null || request.getAmount().compareTo(invoice.getOutstandingBalance()) <= 0,
                "NoOverpayment", "GBP " + request.getAmount() + " is more than the balance GBP "
                        + invoice.getOutstandingBalance());
        if (request.getMethod() == PaymentMethodType.INSURANCE) {
            require(insurance.findPolicy(request.getPolicyId()) != null, "PolicyExists",
                    "unknown policy " + request.getPolicyId());
            require(insurance.verifyPolicy(request.getPolicyId()), "PolicyActive",
                    "policy " + request.getPolicyId() + " has expired");
        }
        return invoice;
    }

    private static void require(boolean condition, String rule, String message) {
        if (!condition) {
            throw new OclViolationException("pre " + rule, message);
        }
    }

    private static void ensure(boolean condition, String rule, String message) {
        if (!condition) {
            throw new OclViolationException("post " + rule, message);
        }
    }
}
