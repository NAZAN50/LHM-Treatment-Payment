package lhm;

import java.math.BigDecimal;
import java.time.LocalDate;

import lhm.billing.BillingManagement;
import lhm.billing.Invoice;
import lhm.billing.Payment;
import lhm.insurance.InsuranceClaim;
import lhm.insurance.InsuranceManagement;
import lhm.insurance.InsurancePolicy;
import lhm.insurance.InsuranceProvider;
import lhm.payment.PaymentRequest;
import lhm.payment.PaymentSystem;
import lhm.people.Client;
import lhm.people.Practitioner;
import lhm.processing.PaymentGateway;
import lhm.processing.PaymentMethodType;
import lhm.treatment.ConsultationCharge;
import lhm.treatment.MedicineCharge;
import lhm.treatment.SurgeryCharge;
import lhm.treatment.TreatmentChargeManagement;
import lhm.treatment.TreatmentCourse;
import lhm.treatment.VaccinationCharge;
import lhm.ui.PaymentUI;

/**
 * Demo of the "Process Treatment Payment" use case for LH Medical (LHM).
 * Runs the main flow and the alternative flows from the use case description.
 * All data is made up and the gateway / insurer are simulated.
 */
public class Main {

    public static void main(String[] args) {
        // ---- wire up the components (see the component diagram) ----
        BillingManagement billing = new BillingManagement();
        TreatmentChargeManagement treatment = new TreatmentChargeManagement();
        InsuranceManagement insurance = new InsuranceManagement();
        PaymentGateway gateway = new PaymentGateway("SimPay", "https://gateway.example/api");
        PaymentSystem paymentSystem = new PaymentSystem(billing, treatment, insurance, gateway);
        PaymentUI ui = new PaymentUI(paymentSystem);

        InsuranceProvider insurer = new InsuranceProvider("INS-01", "Northbridge Health",
                "https://claims.northbridge.example", new BigDecimal("0.80"));

        Practitioner doctor = new Practitioner("P-01", "Dr Sam Lewis", "s.lewis@lhm.example",
                "020 7946 0001", "ST-100", "General surgery");
        Client amira = new Client("C-01", "Amira Khan", "amira@mail.example", "07700 900111",
                LocalDate.of(1990, 4, 12), "London");
        Client tom = new Client("C-02", "Tom Reid", "tom@mail.example", "07700 900222",
                LocalDate.of(1978, 9, 3), "Ealing");

        LocalDate today = LocalDate.now();

        // =========================================================
        System.out.println("=== Scenario 1: main flow - client pays the whole bill by card ===");
        TreatmentCourse course1 = new TreatmentCourse("TC-01", today.minusDays(10));
        course1.addCharge(new ConsultationCharge("CH-01", "General", 60, new BigDecimal("80.00"), today.minusDays(10)));
        course1.addCharge(new VaccinationCharge("CH-02", "Hepatitis B", 2, new BigDecimal("45.00"), today.minusDays(9)));
        course1.addCharge(new MedicineCharge("CH-03", "Amoxicillin 500mg", 20, new BigDecimal("1.50"),
                new BigDecimal("5.00"), today.minusDays(9)));
        doctor.estimateCost(course1);
        doctor.recordFinalCost(course1, course1.calculateTotal());
        amira.addCourse(course1);
        treatment.addCourse(course1);

        Invoice invoice1 = paymentSystem.generateInvoice("TC-01");
        ui.showInvoice(invoice1.getInvoiceId());
        ui.pay(ui.selectPaymentMethod(invoice1.getInvoiceId(), PaymentMethodType.CARD, "tok_visa_4242"));
        System.out.println("  Invoice status: " + invoice1.getStatus());

        // =========================================================
        System.out.println();
        System.out.println("=== Scenario 2: alternative A - insurance first, client pays the rest ===");
        TreatmentCourse course2 = new TreatmentCourse("TC-02", today.minusDays(30));
        course2.addCharge(new SurgeryCharge("CH-04", "KNEE-ARTH", new BigDecimal("500.00"), new BigDecimal("2"),
                new BigDecimal("1200.00"), today.minusDays(20)));
        course2.addCharge(new ConsultationCharge("CH-05", "Follow-up", 30, new BigDecimal("80.00"), today.minusDays(5)));
        course2.addCharge(new MedicineCharge("CH-06", "Ibuprofen 400mg", 30, new BigDecimal("0.40"),
                new BigDecimal("5.00"), today.minusDays(5)));
        course2.restart(new BigDecimal("50.00"));   // the course was restarted, so a fee is added
        tom.addCourse(course2);
        treatment.addCourse(course2);

        InsurancePolicy tomsPolicy = new InsurancePolicy("POL-7781", insurer, new BigDecimal("5000.00"),
                new BigDecimal("0.02"), today.plusYears(1), "SURGERY", "CONSULTATION");
        tom.addPolicy(tomsPolicy);
        insurance.addPolicy(tomsPolicy);

        Invoice invoice2 = paymentSystem.generateInvoice("TC-02");
        ui.showInvoice(invoice2.getInvoiceId());

        System.out.println("  Step 1 - claim from insurance (medicine is not covered by this policy)");
        ui.pay(ui.selectPaymentMethod(invoice2.getInvoiceId(), PaymentMethodType.INSURANCE, "POL-7781"));
        for (InsuranceClaim claim : insurance.getClaims(invoice2.getInvoiceId())) {
            System.out.println("    " + claim);
        }
        ui.showInvoice(invoice2.getInvoiceId());

        System.out.println("  Step 2 - client pays the remainder by card (gateway is slow, so it retries)");
        ui.pay(ui.selectPaymentMethod(invoice2.getInvoiceId(), PaymentMethodType.CARD, "tok_slow_mastercard"));
        System.out.println("  Invoice status: " + invoice2.getStatus());

        // =========================================================
        System.out.println();
        System.out.println("=== Scenario 3: alternatives B and C - expired policy, declined card ===");
        TreatmentCourse course3 = new TreatmentCourse("TC-03", today.minusDays(3));
        course3.addCharge(new ConsultationCharge("CH-07", "Specialist", 45, new BigDecimal("120.00"), today.minusDays(3)));
        amira.addCourse(course3);
        treatment.addCourse(course3);

        InsurancePolicy oldPolicy = new InsurancePolicy("POL-1150", insurer, new BigDecimal("2000.00"),
                new BigDecimal("0.02"), today.minusMonths(2), "CONSULTATION");
        amira.addPolicy(oldPolicy);
        insurance.addPolicy(oldPolicy);

        Invoice invoice3 = paymentSystem.generateInvoice("TC-03");
        ui.showInvoice(invoice3.getInvoiceId());
        System.out.println("  Try insurance with an expired policy:");
        ui.pay(ui.selectPaymentMethod(invoice3.getInvoiceId(), PaymentMethodType.INSURANCE, "POL-1150"));
        System.out.println("  Try a card that the bank declines:");
        ui.pay(ui.selectPaymentMethod(invoice3.getInvoiceId(), PaymentMethodType.CARD, "tok_declined_amex"));
        System.out.println("  Pay by bank transfer instead:");
        ui.pay(ui.selectPaymentMethod(invoice3.getInvoiceId(), PaymentMethodType.BANK_TRANSFER, "tok_bank_0099"));
        System.out.println("  Payment history for " + invoice3.getInvoiceId() + ":");
        for (Payment p : invoice3.getPayments()) {
            System.out.println("    " + p);
        }
        System.out.println("  Invoice status: " + invoice3.getStatus());

        // =========================================================
        System.out.println();
        System.out.println("=== Scenario 4: partial payment and invalid requests ===");
        TreatmentCourse course4 = new TreatmentCourse("TC-04", today);
        course4.addCharge(new VaccinationCharge("CH-08", "Flu", 1, new BigDecimal("30.00"), today));
        tom.addCourse(course4);
        treatment.addCourse(course4);
        Invoice invoice4 = paymentSystem.generateInvoice("TC-04");

        System.out.println("  Client pays GBP 10.00 now:");
        ui.pay(new PaymentRequest(invoice4.getInvoiceId(), new BigDecimal("10.00"), PaymentMethodType.CARD, null, "tok_visa_1111"));
        System.out.println("  Invoice status: " + invoice4.getStatus());
        System.out.println("  Client tries to pay GBP 50.00 (more than is owed):");
        ui.pay(new PaymentRequest(invoice4.getInvoiceId(), new BigDecimal("50.00"), PaymentMethodType.CARD, null, "tok_visa_1111"));
        System.out.println("  Someone tries to pay invoice 1 again:");
        ui.pay(new PaymentRequest(invoice1.getInvoiceId(), null, PaymentMethodType.CARD, null, "tok_visa_4242"));
        System.out.println("  Unknown invoice number:");
        ui.pay(new PaymentRequest("INV-9999", null, PaymentMethodType.CARD, null, "tok_visa_4242"));
    }
}
