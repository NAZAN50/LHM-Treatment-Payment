package lhm.tests;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import lhm.billing.BillingManagement;
import lhm.billing.Invoice;
import lhm.billing.InvoiceStatus;
import lhm.billing.Payment;
import lhm.billing.PaymentStatus;
import lhm.insurance.InsuranceClaim;
import lhm.insurance.InsuranceManagement;
import lhm.insurance.InsurancePolicy;
import lhm.insurance.InsuranceProvider;
import lhm.ocl.CheckedPaymentSystem;
import lhm.ocl.OclConstraints;
import lhm.payment.PaymentRequest;
import lhm.payment.PaymentResult;
import lhm.payment.PaymentSystem;
import lhm.processing.PaymentGateway;
import lhm.processing.PaymentMethodType;
import lhm.processing.PaymentProcessor;
import lhm.treatment.ConsultationCharge;
import lhm.treatment.MedicineCharge;
import lhm.treatment.SurgeryCharge;
import lhm.treatment.TreatmentCharge;
import lhm.treatment.TreatmentChargeManagement;
import lhm.treatment.TreatmentCourse;
import lhm.treatment.VaccinationCharge;

/**
 * Unit, component and system tests for the Process Treatment Payment use case,
 * plus tests for the OCL checks in lhm.ocl.
 * Dates are always relative to today, because InsurancePolicy.isActive()
 * compares the expiry date with LocalDate.now().
 */
final class PaymentTests {

    private PaymentTests() {
    }

    /** Builds the same components as Main, with fresh objects for every test. */
    private static final class Fixture {
        final LocalDate today = LocalDate.now();
        final BillingManagement billing = new BillingManagement();
        final TreatmentChargeManagement treatment = new TreatmentChargeManagement();
        final InsuranceManagement insurance = new InsuranceManagement();
        final InsuranceProvider insurer = new InsuranceProvider("INS-T", "Test Insurer",
                "https://claims.test.example", new BigDecimal("0.80"));
        final PaymentGateway gateway;
        final PaymentSystem system;

        Fixture() {
            this(new PaymentGateway("TestPay", "https://gateway.test.example"));
        }

        Fixture(PaymentGateway gateway) {
            this.gateway = gateway;
            this.system = new PaymentSystem(billing, treatment, insurance, gateway);
        }

        TreatmentCourse course(String id, TreatmentCharge... charges) {
            TreatmentCourse c = new TreatmentCourse(id, today.minusDays(7));
            for (TreatmentCharge ch : charges) {
                c.addCharge(ch);
            }
            treatment.addCourse(c);
            return c;
        }

        InsurancePolicy policy(String number, String limit, LocalDate expiry, String... covered) {
            InsurancePolicy p = new InsurancePolicy(number, insurer, new BigDecimal(limit),
                    new BigDecimal("0.02"), expiry, covered);
            insurance.addPolicy(p);
            return p;
        }

        ConsultationCharge consult(String id, int mins, String fee) {
            return new ConsultationCharge(id, "General", mins, new BigDecimal(fee), today);
        }

        SurgeryCharge knee(String id) {   // 500 + 2 h x 350 + 1200 = 2400.00
            return new SurgeryCharge(id, "KNEE-ARTH", new BigDecimal("500.00"), new BigDecimal("2"),
                    new BigDecimal("1200.00"), today);
        }

        MedicineCharge ibuprofen(String id) {   // 5.00 + 30 x 0.40 = 17.00
            return new MedicineCharge(id, "Ibuprofen 400mg", 30, new BigDecimal("0.40"), new BigDecimal("5.00"), today);
        }

        PaymentRequest card(String invoiceId, String amount, String token) {
            return new PaymentRequest(invoiceId, amount == null ? null : new BigDecimal(amount),
                    PaymentMethodType.CARD, null, token);
        }

        PaymentRequest insurance(String invoiceId, String policyNumber) {
            return new PaymentRequest(invoiceId, null, PaymentMethodType.INSURANCE, policyNumber, null);
        }
    }

    /** Gateway that counts calls and can be told to always time out (for flow B). */
    private static final class CountingGateway extends PaymentGateway {
        int calls;
        final boolean alwaysTimeout;

        CountingGateway(boolean alwaysTimeout) {
            super("CountingPay", "https://gateway.test.example");
            this.alwaysTimeout = alwaysTimeout;
        }

        @Override
        public PaymentResult authorise(BigDecimal amount, String cardToken) {
            calls++;
            return alwaysTimeout ? PaymentResult.timeout() : super.authorise(amount, cardToken);
        }
    }

    private static long count(Invoice inv, PaymentMethodType method, PaymentStatus status) {
        return inv.getPayments().stream().filter(p -> p.getMethod() == method && p.getStatus() == status).count();
    }

    static void register(TestRunner r) {

        // ------------------------------------------------ unit tests: charge amounts (Bridge abstraction side)
        r.add("T01 Consultation: 30 min costs exactly one 30-minute fee", () -> {
            Fixture f = new Fixture();
            Expect.money("80.00", f.consult("C1", 30, "80.00").calculateAmount(), "30 min at 80.00");
        });

        r.add("T02 Consultation: pro-rata for 45 min and 1 min (rounding HALF_UP)", () -> {
            Fixture f = new Fixture();
            Expect.money("180.00", f.consult("C1", 45, "120.00").calculateAmount(), "45 min at 120.00");
            Expect.money("2.67", f.consult("C2", 1, "80.00").calculateAmount(), "1 min at 80.00 = 2.666..");
        });

        r.add("T03 Surgery: base fee + theatre hours x 350 + surgeon fee", () -> {
            Expect.money("2400.00", new Fixture().knee("S1").calculateAmount(), "500 + 2 x 350 + 1200");
        });

        r.add("T04 Vaccination doses x price; medicine dispensing fee + qty x price", () -> {
            LocalDate d = LocalDate.now();
            Expect.money("90.00", new VaccinationCharge("V1", "Hep B", 2, new BigDecimal("45.00"), d).calculateAmount(), "2 x 45");
            Expect.money("17.00", new Fixture().ibuprofen("M1").calculateAmount(), "5 + 30 x 0.40");
        });

        r.add("T05 OCL: a 0-minute consultation is accepted by the constructor but breaks AmountPositive", () -> {
            List<String> broken = OclConstraints.checkCharge(new Fixture().consult("C0", 0, "80.00"));
            Expect.breaks("AmountPositive", broken, "zero-length consultation");
            Expect.breaks("ConsultationLength", broken, "zero-length consultation");
        });

        // ------------------------------------------------ unit tests: the Bridge and the invoice
        r.add("T06 settle() with no processor throws IllegalStateException", () -> {
            Fixture f = new Fixture();
            TreatmentCharge c = f.consult("C1", 30, "80.00");
            Invoice inv = new Invoice("INV-T06", "TC-T06", List.of(c));
            Expect.throwsA(IllegalStateException.class, () -> c.settle(inv));
        });

        r.add("T07 Bridge: a stub processor gets the outstanding amount, and a limit is respected", () -> {
            Fixture f = new Fixture();
            TreatmentCharge c = f.consult("C1", 30, "80.00");
            Invoice inv = new Invoice("INV-T07", "TC-T07", List.of(c));
            final BigDecimal[] seen = new BigDecimal[1];
            c.setProcessor(new PaymentProcessor() {
                @Override
                public PaymentResult processPayment(Invoice invoice, BigDecimal amount) {
                    seen[0] = amount;
                    return PaymentResult.ok("STUB", amount, "stub");
                }

                @Override
                public String getMethodName() {
                    return "Stub";
                }
            });
            c.settle(inv, new BigDecimal("30.00"));
            Expect.money("30.00", seen[0], "first call limited to 30.00");
            Expect.money("50.00", c.getOutstandingAmount(), "left on the charge");
            c.settle(inv);
            Expect.money("50.00", seen[0], "second call gets the rest");
            Expect.isTrue(c.isPaid(), "charge is now paid");
        });

        r.add("T08 Invoice adds the restart fee and other-hospital charges as surcharges", () -> {
            Fixture f = new Fixture();
            TreatmentCourse course = f.course("TC-T08", f.consult("C1", 30, "80.00"));
            course.restart(new BigDecimal("50.00"));
            course.addExternalCharges(new BigDecimal("120.00"));
            Invoice inv = f.system.generateInvoice("TC-T08");
            Expect.money("170.00", inv.getSurcharges(), "50 + 120");
            Expect.money("250.00", inv.calculateTotal(), "80 + 170");
        });

        r.add("T09 Declined card: attempt kept as DECLINED, balance and status unchanged", () -> {
            Fixture f = new Fixture();
            f.course("TC-T09", f.consult("C1", 30, "80.00"));
            Invoice inv = f.system.generateInvoice("TC-T09");
            PaymentResult res = f.system.processTreatmentPayment(f.card(inv.getInvoiceId(), null, "tok_declined_x"));
            Expect.isTrue(!res.isSuccess(), "payment fails");
            Expect.same(1L, count(inv, PaymentMethodType.CARD, PaymentStatus.DECLINED), "declined attempt recorded");
            Expect.money("80.00", inv.getOutstandingBalance(), "balance");
            Expect.same(InvoiceStatus.ISSUED, inv.getStatus(), "status");
        });

        r.add("T10 OCL: forcing PAID while money is owed breaks StatusMatchesBalance", () -> {
            Fixture f = new Fixture();
            f.course("TC-T10", f.consult("C1", 30, "80.00"));
            Invoice inv = f.system.generateInvoice("TC-T10");
            Expect.isTrue(OclConstraints.checkInvoice(inv).isEmpty(), "new invoice holds every invariant");
            inv.updateStatus(InvoiceStatus.PAID);   // the core class allows this
            Expect.breaks("StatusMatchesBalance", OclConstraints.checkInvoice(inv), "PAID with GBP 80.00 owed");
        });

        // ------------------------------------------------ component tests: insurance
        r.add("T11 Insurer pays 80% of a covered charge and adds a 2% surcharge", () -> {
            Fixture f = new Fixture();
            f.course("TC-T11", f.knee("S1"));
            f.policy("POL-T11", "5000.00", f.today.plusYears(1), "SURGERY");
            Invoice inv = f.system.generateInvoice("TC-T11");
            PaymentResult res = f.system.processTreatmentPayment(f.insurance(inv.getInvoiceId(), "POL-T11"));
            InsuranceClaim claim = f.insurance.getClaims(inv.getInvoiceId()).get(0);
            Expect.money("1920.00", res.getAmountSettled(), "80% of 2400");
            Expect.money("48.00", claim.getSurcharge(), "2% of 2400");
            Expect.same("PARTIAL", claim.getDecision(), "decision");
            Expect.money("528.00", inv.getOutstandingBalance(), "480 + 48 left for the client");
            Expect.same(InvoiceStatus.PARTIALLY_PAID, inv.getStatus(), "status");
        });

        r.add("T12 Coverage limit caps the approval, then the next claim is rejected", () -> {
            Fixture f = new Fixture();
            f.course("TC-T12", f.knee("S1"), f.consult("C1", 30, "80.00"));
            InsurancePolicy p = f.policy("POL-T12", "1000.00", f.today.plusYears(1), "SURGERY", "CONSULTATION");
            Invoice inv = f.system.generateInvoice("TC-T12");
            f.system.processTreatmentPayment(f.insurance(inv.getInvoiceId(), "POL-T12"));
            List<InsuranceClaim> claims = f.insurance.getClaims(inv.getInvoiceId());
            Expect.money("1000.00", claims.get(0).getApprovedAmount(), "capped at the limit");
            Expect.same("REJECTED", claims.get(1).getDecision(), "second claim");
            Expect.money("0.00", p.getRemainingCover(), "limit used up");
            Expect.isTrue(OclConstraints.checkPolicy(p).isEmpty(), "WithinCoverageLimit still holds");
        });

        r.add("T13 Expired policy: claim rejected and the balance is unchanged (flow C)", () -> {
            Fixture f = new Fixture();
            f.course("TC-T13", f.consult("C1", 45, "120.00"));
            f.policy("POL-T13", "2000.00", f.today.minusDays(1), "CONSULTATION");
            Invoice inv = f.system.generateInvoice("TC-T13");
            PaymentResult res = f.system.processTreatmentPayment(f.insurance(inv.getInvoiceId(), "POL-T13"));
            Expect.isTrue(!res.isSuccess(), "nothing settled");
            Expect.same("REJECTED", f.insurance.getClaims(inv.getInvoiceId()).get(0).getDecision(), "decision");
            Expect.money("180.00", inv.getOutstandingBalance(), "balance");
        });

        r.add("T14 Charge types the policy does not cover are not claimed", () -> {
            Fixture f = new Fixture();
            f.course("TC-T14", f.knee("S1"), f.ibuprofen("M1"));
            f.policy("POL-T14", "5000.00", f.today.plusYears(1), "SURGERY");
            Invoice inv = f.system.generateInvoice("TC-T14");
            f.system.processTreatmentPayment(f.insurance(inv.getInvoiceId(), "POL-T14"));
            Expect.same(1, f.insurance.getClaims(inv.getInvoiceId()).size(), "only the surgery is claimed");
            Expect.money("17.00", inv.getCharges().get(1).getOutstandingAmount(), "medicine still owed");
        });

        // ------------------------------------------------ system tests: the whole use case
        r.add("T15 Main flow: whole bill paid by card -> PAID and a receipt", () -> {
            Fixture f = new Fixture();
            f.course("TC-T15", f.consult("C1", 60, "80.00"), f.ibuprofen("M1"));
            Invoice inv = f.system.generateInvoice("TC-T15");
            PaymentResult res = f.system.processTreatmentPayment(f.card(inv.getInvoiceId(), null, "tok_visa_4242"));
            Expect.money("177.00", res.getAmountSettled(), "160 + 17");
            Expect.same(InvoiceStatus.PAID, inv.getStatus(), "status");
            Expect.isTrue(f.system.issueReceipt(res.getPaymentId()) != null, "receipt issued");
        });

        r.add("T16 Flow A: insurance then card; the card pays each charge separately", () -> {
            Fixture f = new Fixture();
            TreatmentCourse course = f.course("TC-T16", f.knee("S1"), f.consult("C1", 30, "80.00"), f.ibuprofen("M1"));
            course.restart(new BigDecimal("50.00"));
            f.policy("POL-T16", "5000.00", f.today.plusYears(1), "SURGERY", "CONSULTATION");
            Invoice inv = f.system.generateInvoice("TC-T16");
            f.system.processTreatmentPayment(f.insurance(inv.getInvoiceId(), "POL-T16"));
            Expect.money("612.60", inv.getOutstandingBalance(), "after insurance");
            f.system.processTreatmentPayment(f.card(inv.getInvoiceId(), null, "tok_visa_4242"));
            Expect.same(InvoiceStatus.PAID, inv.getStatus(), "status");
            Expect.same(4L, count(inv, PaymentMethodType.CARD, PaymentStatus.AUTHORISED),
                    "3 charges + extra fees = 4 card authorisations for one request");
        });

        r.add("T17 Flow B: gateway times out once, the retry succeeds", () -> {
            CountingGateway g = new CountingGateway(false);
            Fixture f = new Fixture(g);
            f.course("TC-T17", f.consult("C1", 30, "80.00"));
            Invoice inv = f.system.generateInvoice("TC-T17");
            PaymentResult res = f.system.processTreatmentPayment(f.card(inv.getInvoiceId(), null, "tok_slow_mc"));
            Expect.isTrue(res.isSuccess(), "paid on the retry");
            Expect.same(2, g.calls, "gateway called twice");
        });

        r.add("T18 Flow B boundary: gateway never answers, gives up after exactly 3 attempts", () -> {
            CountingGateway g = new CountingGateway(true);
            Fixture f = new Fixture(g);
            f.course("TC-T18", f.consult("C1", 30, "80.00"));
            Invoice inv = f.system.generateInvoice("TC-T18");
            PaymentResult res = f.system.processTreatmentPayment(f.card(inv.getInvoiceId(), null, "tok_visa_4242"));
            Expect.isTrue(!res.isSuccess(), "payment fails");
            Expect.same(3, g.calls, "3 attempts, not 4");
            Expect.money("80.00", inv.getOutstandingBalance(), "balance unchanged");
        });

        r.add("T19 Partial payment leaves PARTIALLY_PAID with the right balance", () -> {
            Fixture f = new Fixture();
            f.course("TC-T19", new VaccinationCharge("V1", "Flu", 1, new BigDecimal("30.00"), f.today));
            Invoice inv = f.system.generateInvoice("TC-T19");
            f.system.processTreatmentPayment(f.card(inv.getInvoiceId(), "10.00", "tok_visa_1111"));
            Expect.same(InvoiceStatus.PARTIALLY_PAID, inv.getStatus(), "status");
            Expect.money("20.00", inv.getOutstandingBalance(), "balance");
        });

        r.add("T20 Boundary: paying 30.01 on a 30.00 bill is refused, exactly 30.00 is accepted", () -> {
            Fixture f = new Fixture();
            f.course("TC-T20", new VaccinationCharge("V1", "Flu", 1, new BigDecimal("30.00"), f.today));
            Invoice inv = f.system.generateInvoice("TC-T20");
            PaymentResult over = f.system.processTreatmentPayment(f.card(inv.getInvoiceId(), "30.01", "tok_visa_1111"));
            Expect.isTrue(!over.isSuccess() && over.getMessage().contains("more than the outstanding"), "30.01 refused");
            f.system.processTreatmentPayment(f.card(inv.getInvoiceId(), "30.00", "tok_visa_1111"));
            Expect.same(InvoiceStatus.PAID, inv.getStatus(), "30.00 pays it off");
        });

        r.add("T21 Invalid requests are refused with a reason and nothing is recorded", () -> {
            Fixture f = new Fixture();
            f.course("TC-T21", f.consult("C1", 30, "80.00"));
            Invoice inv = f.system.generateInvoice("TC-T21");
            PaymentResult unknown = f.system.processTreatmentPayment(f.card("INV-9999", null, "tok_visa_4242"));
            PaymentResult noToken = f.system.processTreatmentPayment(f.card(inv.getInvoiceId(), null, null));
            Expect.isTrue(unknown.getMessage().contains("not found"), "unknown invoice");
            Expect.isTrue(noToken.getMessage().contains("incomplete"), "missing card token");
            Expect.same(0, inv.getPayments().size(), "no payment records");
        });

        // ------------------------------------------------ OCL enforcement (lhm.ocl)
        r.add("T22 OCL decorator refuses an overpayment (pre NoOverpayment)", () -> {
            Fixture f = new Fixture();
            f.course("TC-T22", f.consult("C1", 30, "80.00"));
            CheckedPaymentSystem checked = new CheckedPaymentSystem(f.system, f.billing, f.insurance);
            Invoice inv = checked.generateInvoice("TC-T22");
            Expect.violates("NoOverpayment", () -> checked.processTreatmentPayment(f.card(inv.getInvoiceId(), "80.01", "tok_visa_1")));
            Expect.same(0, inv.getPayments().size(), "nothing recorded");
        });

        r.add("T23 OCL decorator stops an expired policy before any claim is made (pre PolicyActive)", () -> {
            Fixture f = new Fixture();
            f.course("TC-T23", f.consult("C1", 30, "80.00"));
            f.policy("POL-T23", "2000.00", f.today.minusDays(1), "CONSULTATION");
            CheckedPaymentSystem checked = new CheckedPaymentSystem(f.system, f.billing, f.insurance);
            Invoice inv = checked.generateInvoice("TC-T23");
            Expect.violates("PolicyActive", () -> checked.processTreatmentPayment(f.insurance(inv.getInvoiceId(), "POL-T23")));
            Expect.same(0, f.insurance.getClaims(inv.getInvoiceId()).size(), "no claim sent to the insurer");
            Expect.same(0, inv.getPayments().size(), "no payment record");
        });

        r.add("T24 OCL decorator: insurance then card passes every post-condition and invariant", () -> {
            Fixture f = new Fixture();
            TreatmentCourse course = f.course("TC-T24", f.knee("S1"), f.consult("C1", 30, "80.00"), f.ibuprofen("M1"));
            course.restart(new BigDecimal("50.00"));
            f.policy("POL-T24", "5000.00", f.today.plusYears(1), "SURGERY", "CONSULTATION");
            CheckedPaymentSystem checked = new CheckedPaymentSystem(f.system, f.billing, f.insurance);
            Invoice inv = checked.generateInvoice("TC-T24");
            checked.processTreatmentPayment(f.insurance(inv.getInvoiceId(), "POL-T24"));
            checked.processTreatmentPayment(f.card(inv.getInvoiceId(), null, "tok_visa_4242"));
            Expect.same(InvoiceStatus.PAID, inv.getStatus(), "status");
            Expect.isTrue(OclConstraints.checkInvoice(inv).isEmpty(), "all Invoice invariants hold");
            for (InsuranceClaim c : f.insurance.getClaims(inv.getInvoiceId())) {
                Expect.isTrue(OclConstraints.checkClaim(c).isEmpty(), "claim invariants hold for " + c.getClaimId());
            }
        });

        r.add("T25 OCL: restarting with a zero fee breaks RestartFeeConsistent", () -> {
            Fixture f = new Fixture();
            TreatmentCourse course = f.course("TC-T25", f.consult("C1", 30, "80.00"));
            Expect.isTrue(OclConstraints.checkCourse(course).isEmpty(), "fresh course is fine");
            course.restart(BigDecimal.ZERO);   // the core class allows this
            Expect.breaks("RestartFeeConsistent", OclConstraints.checkCourse(course), "restart with no fee");
        });

        r.add("T26 OCL: an approved claim's surcharge is 2% of the claimed amount", () -> {
            Fixture f = new Fixture();
            f.course("TC-T26", f.consult("C1", 30, "80.00"));
            f.policy("POL-T26", "5000.00", f.today.plusYears(1), "CONSULTATION");
            Invoice inv = f.system.generateInvoice("TC-T26");
            f.system.processTreatmentPayment(f.insurance(inv.getInvoiceId(), "POL-T26"));
            InsuranceClaim c = f.insurance.getClaims(inv.getInvoiceId()).get(0);
            Expect.money("1.60", c.getSurcharge(), "2% of 80.00");
            Expect.isTrue(OclConstraints.checkClaim(c).isEmpty(), "claim invariants hold");
            for (Payment p : inv.getPayments()) {
                Expect.isTrue(p.getAmount().signum() > 0, "payment amounts are positive");
            }
        });

        r.add("T27 OCL decorator refuses to bill the same course twice (pre ChargeBilledOnce)", () -> {
            Fixture f = new Fixture();
            f.course("TC-T27", f.consult("C1", 30, "80.00"));
            Invoice first = f.system.generateInvoice("TC-T27");
            Invoice second = f.system.generateInvoice("TC-T27");   // the core class allows this
            Expect.isTrue(!first.getInvoiceId().equals(second.getInvoiceId()), "core makes two invoices for one course");
            f.course("TC-T27B", f.consult("C2", 30, "80.00"));
            CheckedPaymentSystem checked = new CheckedPaymentSystem(f.system, f.billing, f.insurance);
            checked.generateInvoice("TC-T27B");
            Expect.violates("ChargeBilledOnce", () -> checked.generateInvoice("TC-T27B"));
        });
    }
}
