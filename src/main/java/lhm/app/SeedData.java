package lhm.app;

import java.time.LocalDate;
import lhm.gateway.LegacyBillingGateway;
import lhm.gateway.OnlineGateway;
import lhm.gateway.TerminalGateway;
import lhm.insurance.InsurancePolicy;
import lhm.insurance.Insurer;
import lhm.insurance.SurchargeRule;
import lhm.system.PaymentSystem;
import lhm.treatment.ConsultationItem;
import lhm.treatment.ExternalServiceCharge;
import lhm.treatment.MedicineItem;
import lhm.treatment.OperationItem;
import lhm.treatment.OtherHospital;
import lhm.treatment.PrescriptionItem;
import lhm.treatment.TreatmentCourse;
import lhm.treatment.VaccinationItem;
import lhm.users.Client;
import lhm.users.Consultant;
import lhm.users.Practitioner;
import lhm.users.Surgeon;
import lhm.util.Money;

/**
 * Seed / test data used by both the demo (Main) and the JUnit tests.
 * Each course is designed to exercise one path of the use case:
 *   CRS-001  self-pay, walk-in, card terminal            (main success path)
 *   CRS-002  insured, restarted, external charge, partial cover + balance  (A2, extends)
 *   CRS-003  provisional external charge, declined card, retry online      (A4, A5)
 */
public class SeedData {

    public static final LocalDate TODAY = LocalDate.of(2026, 11, 20);

    public final PaymentSystem system = new PaymentSystem(Money.of("150.00"), TODAY);

    // ---- users
    public final Practitioner drKhan = new Practitioner("P001", "Dr Omar Khan", "o.khan@lhm.co.uk", "khan#2026", "General Practice");
    public final Practitioner drRahman = new Practitioner("P002", "Dr Aisha Rahman", "a.rahman@lhm.co.uk", "rahman#2026", "Orthopaedics");
    public final Surgeon drLee = new Surgeon("S001", "Dr Daniel Lee", "d.lee@lhm.co.uk", "lee#2026", "Knee surgery");
    public final Consultant drPatel = new Consultant("CN01", "Dr Priya Patel", "p.patel@lhm.co.uk", "patel#2026", "Endocrinology");
    public final Client sara = new Client("C001", "Sara Ahmed", "sara@mail.com", "sara#123", "12 Baker St, London");
    public final Client james = new Client("C002", "James Wilson", "james@mail.com", "james#123", "4 Hill Rd, London");
    public final Client maria = new Client("C003", "Maria Lopez", "maria@mail.com", "maria#123", "9 Park Ave, London");

    // ---- external organisations
    public final Insurer healthFirst = new Insurer("HF", "HealthFirst Insurance", "claims@healthfirst.co.uk");
    public final OtherHospital stMarys = new OtherHospital("SMH", "St Mary's Hospital");
    public final OtherHospital royalClinic = new OtherHospital("RCL", "Royal Clinic");

    // ---- payment channels (Bridge implementors)
    public final TerminalGateway terminal = new TerminalGateway("RECEPTION-01", Money.of("500.00"));
    public final OnlineGateway online = new OnlineGateway("https://pay.lhm.co.uk/api");
    public final LegacyBillingGateway legacy = new LegacyBillingGateway("billing.lhm.local");

    // ---- policies
    public final InsurancePolicy jamesPolicy;
    public final InsurancePolicy mariaExpiredPolicy;

    // ---- courses
    public final TreatmentCourse course1;
    public final TreatmentCourse course2;
    public final TreatmentCourse course3;
    public final ExternalServiceCharge royalClinicCharge;

    public SeedData() {
        system.registerUser(drKhan);
        system.registerUser(drRahman);
        system.registerUser(drLee);
        system.registerUser(drPatel);
        system.registerUser(sara);
        system.registerUser(james);
        system.registerUser(maria);

        // Policy: coverage GBP 2,000; surcharges 5% on operations, 10% on insulin
        jamesPolicy = new InsurancePolicy("POL-1001", healthFirst, james,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), Money.of("2000.00"));
        jamesPolicy.addRule(new SurchargeRule("OPERATION", null, 0.05));
        jamesPolicy.addRule(new SurchargeRule("MEDICINE", "Insulin", 0.10));

        mariaExpiredPolicy = new InsurancePolicy("POL-3003", healthFirst, maria,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31), Money.of("5000.00"));

        // CRS-001 Sara: walk-in GP visit, vaccination, antibiotics, repeat prescription = 192.00
        course1 = new TreatmentCourse("CRS-001", sara, drKhan, LocalDate.of(2026, 11, 2), Money.of("200.00"));
        course1.addItem(new ConsultationItem("I-101", "GP check-up", 20, Money.of("80.00"), Money.of("20.00")));
        course1.addItem(new VaccinationItem("I-102", "Influenza", Money.of("30.00"), Money.of("15.00")));
        course1.addItem(new MedicineItem("I-103", "Amoxicillin", Money.of("2.50"), 14));
        course1.addItem(new PrescriptionItem("I-104", "Amoxicillin 500mg", Money.of("12.00"), true));

        // CRS-002 James: knee operation, restarted course, MRI at St Mary's = 2,450.00
        course2 = new TreatmentCourse("CRS-002", james, drKhan, LocalDate.of(2026, 9, 14), Money.of("2300.00"));
        course2.addPractitioner(drLee);
        course2.addPractitioner(drPatel);
        course2.addItem(new OperationItem("I-201", "Knee arthroscopy", Money.of("1800.00")));
        course2.addItem(new ConsultationItem("I-202", "Endocrinology review", 45, Money.of("120.00"), Money.of("30.00")));
        course2.addItem(new MedicineItem("I-203", "Insulin", Money.of("25.00"), 4));
        stMarys.submitCharge(course2, Money.of("250.00")).confirm();
        course2.restart();

        // CRS-003 Maria: shoulder operation, Royal Clinic physiotherapy charge still provisional = 1,020.00
        course3 = new TreatmentCourse("CRS-003", maria, drRahman, LocalDate.of(2026, 10, 5), Money.of("1000.00"));
        course3.addItem(new OperationItem("I-301", "Shoulder decompression", Money.of("650.00")));
        course3.addItem(new ConsultationItem("I-302", "Post-op review", 30, Money.of("60.00"), Money.of("10.00")));
        royalClinicCharge = royalClinic.submitCharge(course3, Money.of("300.00"));

        system.addCourse(course1);
        system.addCourse(course2);
        system.addCourse(course3);
    }
}
