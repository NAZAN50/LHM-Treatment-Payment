# OCL checks and tests (Assignment 2)

These two packages were added for **Assignment 2** (Tasks 2 and 3). The classes from
Assignment 1's design in the other packages were not changed.

| Package | Classes | What it does |
|---|---|---|
| `lhm.ocl` | `OclConstraints` | The OCL invariants from the report written as Java checks. Each method takes one object (Invoice, TreatmentCharge, TreatmentCourse, InsurancePolicy, InsuranceClaim) and returns the names of any rules that are broken. |
| `lhm.ocl` | `CheckedPaymentSystem` | A Decorator around `IPaymentManagement`. It checks the OCL pre-conditions, calls the real `PaymentSystem`, then checks the post-conditions and the Invoice invariants. |
| `lhm.ocl` | `OclViolationException` | Thrown when a rule is broken; it carries the rule's name. |
| `lhm.tests` | `TestRunner`, `Expect`, `PaymentTests` | 27 tests (unit, component and system level) written in plain Java, so no JUnit jar is needed. |

## Running the tests

From the project folder (Java 11 or newer):

```
javac -d out $(find src -name "*.java")
java -cp out lhm.tests.TestRunner
```

On Windows (PowerShell):

```
javac -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
java -cp out lhm.tests.TestRunner
```

Each test prints `[PASS]` or `[FAIL]` and the run ends with a summary line,
for example `27 tests run: 27 passed, 0 failed`. The program exits with code 1 if any test fails.
The demo is still run with `java -cp out lhm.Main`.

Dates in the tests are relative to today, because `InsurancePolicy.isActive()` uses the current date.
