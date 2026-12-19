# LHM - Process Treatment Payment (Java)

Java implementation of my UML design for **Applied Software Engineering (CP6UA19O), Assignment 1**.
The case study is LH Medical Company (LHM) and the use case is **Process Treatment Payment**:
a client pays for a treatment course either directly (card / bank transfer) or through
their insurance policy, and the payment is recorded against the invoice.

## How the code matches the design

The packages follow the components in the component diagram (Task 5), and the classes
are the ones from the class diagram (Task 2).

| Package | Component | Main classes |
|---|---|---|
| `lhm.payment` | Payment Management | `PaymentSystem` (system class), `IPaymentManagement`, `PaymentRequest`, `PaymentResult` |
| `lhm.billing` | Billing Management | `BillingManagement`, `IBilling`, `Invoice`, `Payment` |
| `lhm.treatment` | Treatment Charge Management | `TreatmentCourse`, `TreatmentCharge` + 4 subclasses, `ITreatmentCharge` |
| `lhm.processing` | Payment Processing | `PaymentProcessor`, `PatientPayment`, `InsurancePayment`, `PaymentGateway` |
| `lhm.insurance` | Insurance Management | `InsuranceManagement`, `IInsurance`, `InsurancePolicy`, `InsuranceClaim`, `InsuranceProvider` |
| `lhm.people` | (existing client records) | `Person`, `Client`, `Practitioner` |
| `lhm.ui` | Payment UI | `PaymentUI` (console) |

**Bridge pattern (Task 4)**

- Abstraction: `TreatmentCharge` - holds a `PaymentProcessor` and calls it in `settle()`
- Refined abstractions: `ConsultationCharge`, `SurgeryCharge`, `VaccinationCharge`, `MedicineCharge`
- Implementor: `PaymentProcessor` (interface)
- Concrete implementors: `PatientPayment`, `InsurancePayment`

So a new charge type or a new way of paying can be added without touching the other side.

`PaymentSystem.processTreatmentPayment()` follows the sequence diagram (Task 3): validate the
request, then for each unpaid charge choose a processor, settle it, record the payment, and
finally set the invoice to PAID or PARTIALLY_PAID.

The payment gateway and the insurer are external systems, so they are simulated here with
simple rules (see `PaymentGateway` and `InsuranceProvider`). No real card data is used.

## Running it

Needs Java 11 or newer. From the project folder:

```
javac -d out $(find src -name "*.java")
java -cp out lhm.Main
```

On Windows (PowerShell):

```
javac -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
java -cp out lhm.Main
```

Or open the folder in IntelliJ IDEA / Eclipse, mark `src` as the source folder and run `lhm.Main`.

## What the demo shows

1. Main flow - the whole bill is paid by card.
2. Alternative A - insurance pays 80% of the covered items (plus a 2% surcharge), the client pays the rest by card; the gateway times out once and the payment is retried.
3. Alternatives B and C - an expired policy is rejected, a card is declined, then bank transfer works.
4. Partial payment, then invalid requests (amount too high, invoice already paid, unknown invoice).
