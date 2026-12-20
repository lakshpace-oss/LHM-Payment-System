# LHM - Process Treatment Payment (ASE Assignment 2)

Java implementation of the "Process Treatment Payment" use case designed in Assignment 1.

## Requirements
- JDK 17 or later
- NetBeans (any recent version) - JUnit 4.13.2 is downloaded automatically by Maven

## Open in NetBeans
File -> Open Project -> select the `LHMPaymentSystem` folder (NetBeans recognises the pom.xml).

## Run the system
Right-click `src/main/java/lhm/app/Main.java` -> Run File.
The console shows four scenarios (self-pay, insurance with balance, declined card and retry,
business-rule violations), the site-manager course list and the transaction log.

## Run the tests
- All tests: right-click `src/test/java/lhm/AllTests.java` -> Test File, or right-click the project -> Test.
- One class: right-click any `*Test.java` -> Test File.
- Command line: `mvn test`

Expected result: 47 tests, 0 failures.

## Packages
| Package | Contents |
|---|---|
| lhm.app | Main (demo) and SeedData (seed / test data) |
| lhm.system | PaymentSystem (facade), AuthenticationService, CostCalculator, Notification, TransactionLog |
| lhm.users | User hierarchy: Client, Practitioner, Surgeon, Consultant |
| lhm.treatment | TreatmentCourse, TreatmentItem hierarchy, ExternalServiceCharge, OtherHospital |
| lhm.payment | Payment hierarchy (Bridge abstraction), InvoiceReceipt |
| lhm.gateway | PaymentGateway (Bridge implementor) and three concrete gateways |
| lhm.insurance | Insurer, InsurancePolicy, SurchargeRule |
| lhm.ocl | OCL rule checking (Ocl, OclViolationException) |
| lhm.util | Money helper (BigDecimal, 2 decimal places) |
