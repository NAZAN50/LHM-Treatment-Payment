package lhm.payment;

import java.math.BigDecimal;
import java.util.List;

import lhm.billing.IBilling;
import lhm.billing.Invoice;
import lhm.billing.InvoiceStatus;
import lhm.billing.Payment;
import lhm.billing.PaymentStatus;
import lhm.insurance.IInsurance;
import lhm.insurance.InsuranceClaim;
import lhm.insurance.InsurancePolicy;
import lhm.processing.InsurancePayment;
import lhm.processing.PatientPayment;
import lhm.processing.PaymentGateway;
import lhm.processing.PaymentMethodType;
import lhm.processing.PaymentProcessor;
import lhm.treatment.ITreatmentCharge;
import lhm.treatment.TreatmentCharge;
import lhm.treatment.TreatmentCourse;

/**
 * The system class (control class) for the Process Treatment Payment use case.
 * It follows the sequence diagram: validate the request, then for every unpaid
 * charge pick a processor (insurance or patient payment), settle it and record
 * the payment, and finally update the invoice status.
 */
public class PaymentSystem implements IPaymentManagement {

    private IBilling billing;
    private ITreatmentCharge treatment;
    private IInsurance insurance;
    private PaymentGateway gateway;

    private String lastError = "";

    public PaymentSystem(IBilling billing, ITreatmentCharge treatment, IInsurance insurance, PaymentGateway gateway) {
        this.billing = billing;
        this.treatment = treatment;
        this.insurance = insurance;
        this.gateway = gateway;
    }

    @Override
    public Invoice getInvoice(String invoiceId) {
        return billing.findInvoice(invoiceId);
    }

    @Override
    public Invoice generateInvoice(String courseId) {
        TreatmentCourse course = treatment.findCourse(courseId);
        if (course == null) {
            throw new IllegalArgumentException("No treatment course with id " + courseId);
        }
        return billing.createInvoice(course);
    }

    @Override
    public BigDecimal getOutstandingBalance(String invoiceId) {
        return billing.getBalance(invoiceId);
    }

    @Override
    public PaymentResult processTreatmentPayment(PaymentRequest request) {
        if (!validateRequest(request)) {
            return PaymentResult.declined("Invalid payment request - " + lastError);
        }

        Invoice invoice = billing.findInvoice(request.getInvoiceId());
        BigDecimal budget = request.getAmount();      // null means pay everything
        BigDecimal totalSettled = BigDecimal.ZERO;
        String lastPaymentId = null;
        String problem = null;

        // 1. settle each charge that still has something owing on it
        for (TreatmentCharge charge : invoice.getCharges()) {
            if (charge.isPaid()) {
                continue;
            }
            if (budget != null && budget.signum() <= 0) {
                break;
            }

            PaymentProcessor processor = chooseProcessor(request, charge);
            if (processor == null) {
                continue;   // insurance was chosen but this treatment is not on the policy
            }

            BigDecimal attempted = charge.getOutstandingAmount();
            if (budget != null) {
                attempted = attempted.min(budget);
            }

            treatment.assignProcessor(charge.getChargeId(), processor);
            PaymentResult result = treatment.settleCharge(charge.getChargeId(), invoice, budget);

            if (result.isSuccess()) {
                if (result.getAmountSettled().signum() > 0) {
                    Payment p = recordPayment(invoice, result.getAmountSettled(), request.getMethod(), result.getPaymentId());
                    lastPaymentId = p.getPaymentId();
                    totalSettled = totalSettled.add(result.getAmountSettled());
                    if (budget != null) {
                        budget = budget.subtract(result.getAmountSettled());
                    }
                }
            } else {
                recordFailedPayment(invoice, attempted, request.getMethod(), result.getMessage());
                problem = result.getMessage();
                if (request.getMethod() != PaymentMethodType.INSURANCE) {
                    break;   // a declined card won't work for the next charge either
                }
            }
        }

        // 2. restart fee, other-hospital charges and surcharges are not tied to one charge,
        //    so a direct payment clears them as well
        if (problem == null && request.getMethod() != PaymentMethodType.INSURANCE) {
            BigDecimal extra = invoice.getExtraFeesOutstanding();
            if (budget != null) {
                extra = extra.min(budget);
            }
            if (extra.signum() > 0) {
                PatientPayment direct = new PatientPayment(request.getMethod(), gateway, request.getCardToken());
                PaymentResult result = direct.processPayment(invoice, extra);
                if (result.isSuccess()) {
                    Payment p = recordPayment(invoice, extra, request.getMethod(), result.getPaymentId());
                    lastPaymentId = p.getPaymentId();
                    totalSettled = totalSettled.add(extra);
                } else {
                    recordFailedPayment(invoice, extra, request.getMethod(), result.getMessage());
                    problem = result.getMessage();
                }
            }
        }

        // 3. update the invoice status
        BigDecimal balance = invoice.getOutstandingBalance();
        if (balance.signum() <= 0) {
            invoice.updateStatus(InvoiceStatus.PAID);
        } else if (hasAuthorisedPayment(invoice)) {
            invoice.updateStatus(InvoiceStatus.PARTIALLY_PAID);
        }

        if (totalSettled.signum() == 0) {
            return PaymentResult.declined(problem != null ? problem : "Nothing could be settled with this method");
        }
        String message = "Settled GBP " + totalSettled + ", still outstanding GBP " + balance;
        if (problem != null) {
            message += " (" + problem + ")";
        }
        return PaymentResult.ok(lastPaymentId, totalSettled, message);
    }

    @Override
    public InsuranceClaim submitInsuranceClaim(String invoiceId, String policyId) {
        processTreatmentPayment(new PaymentRequest(invoiceId, null, PaymentMethodType.INSURANCE, policyId, null));
        List<InsuranceClaim> claims = insurance.getClaims(invoiceId);
        return claims.isEmpty() ? null : claims.get(claims.size() - 1);
    }

    @Override
    public PaymentStatus checkPaymentStatus(String paymentId) {
        Payment p = billing.findPayment(paymentId);
        return p == null ? null : p.getStatus();
    }

    @Override
    public String issueReceipt(String paymentId) {
        Payment p = billing.findPayment(paymentId);
        if (p == null || !p.isAuthorised()) {
            return null;
        }
        return "RCPT-" + p.getPaymentId().substring(4) + " | " + p.getMethod()
                + " | " + p.getPaymentDate() + " | ref " + p.getTransactionRef();
    }

    // ---------------- private helpers ----------------

    private boolean validateRequest(PaymentRequest request) {
        if (request == null || !request.isValid()) {
            lastError = "missing or incomplete details";
            return false;
        }
        Invoice invoice = billing.findInvoice(request.getInvoiceId());
        if (invoice == null) {
            lastError = "invoice " + request.getInvoiceId() + " not found";
            return false;
        }
        if (invoice.getStatus() == InvoiceStatus.PAID || invoice.getStatus() == InvoiceStatus.CANCELLED) {
            lastError = "invoice is already " + invoice.getStatus();
            return false;
        }
        if (request.getAmount() != null && request.getAmount().compareTo(invoice.getOutstandingBalance()) > 0) {
            lastError = "amount is more than the outstanding balance";
            return false;
        }
        if (request.getMethod() == PaymentMethodType.INSURANCE && insurance.findPolicy(request.getPolicyId()) == null) {
            lastError = "unknown insurance policy " + request.getPolicyId();
            return false;
        }
        return true;
    }

    /** The Bridge decision: which implementor settles this charge. */
    private PaymentProcessor chooseProcessor(PaymentRequest request, TreatmentCharge charge) {
        if (request.getMethod() == PaymentMethodType.INSURANCE) {
            InsurancePolicy policy = insurance.findPolicy(request.getPolicyId());
            if (!policy.covers(charge.getChargeType())) {
                return null;
            }
            return new InsurancePayment(policy, insurance, charge.getChargeType());
        }
        return new PatientPayment(request.getMethod(), gateway, request.getCardToken());
    }

    private Payment recordPayment(Invoice invoice, BigDecimal amount, PaymentMethodType method, String ref) {
        Payment p = new Payment(amount, method);
        p.confirm(ref);
        billing.recordPayment(invoice.getInvoiceId(), p);
        return p;
    }

    private void recordFailedPayment(Invoice invoice, BigDecimal amount, PaymentMethodType method, String reason) {
        Payment p = new Payment(amount, method);
        p.markFailed(reason);
        billing.recordPayment(invoice.getInvoiceId(), p);
    }

    private boolean hasAuthorisedPayment(Invoice invoice) {
        for (Payment p : invoice.getPayments()) {
            if (p.isAuthorised()) {
                return true;
            }
        }
        return false;
    }
}
