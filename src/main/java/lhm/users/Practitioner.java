package lhm.users;

import java.math.BigDecimal;
import lhm.treatment.TreatmentCourse;

/** The contact practitioner responsible for a treatment course. */
public class Practitioner extends User {

    private final String practitionerId;
    private final String specialty;

    public Practitioner(String practitionerId, String name, String email, String password, String specialty) {
        super(practitionerId, name, email, password);
        this.practitionerId = practitionerId;
        this.specialty = specialty;
    }

    @Override
    public Role getRole() {
        return Role.PRACTITIONER;
    }

    /** Use case trigger: the practitioner marks the course ready for payment. */
    public void markReadyForPayment(TreatmentCourse course) {
        course.markReadyForPayment();
    }

    /** The practitioner reviews the cost calculated by the system. */
    public BigDecimal reviewFinalCost(BigDecimal calculatedCost) {
        return calculatedCost;
    }

    public String getPractitionerId() {
        return practitionerId;
    }

    public String getSpecialty() {
        return specialty;
    }
}
