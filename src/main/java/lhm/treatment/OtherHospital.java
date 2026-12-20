package lhm.treatment;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** External provider that charges for specialised services used in a course. */
public class OtherHospital {

    private final String hospitalId;
    private final String name;
    private final List<ExternalServiceCharge> charges = new ArrayList<>();
    private int nextChargeNo = 1;

    public OtherHospital(String hospitalId, String name) {
        this.hospitalId = hospitalId;
        this.name = name;
    }

    /** Submits a (provisional) charge and attaches it to the course. */
    public ExternalServiceCharge submitCharge(TreatmentCourse course, BigDecimal amount) {
        ExternalServiceCharge charge =
                new ExternalServiceCharge(hospitalId + "-CH" + (nextChargeNo++), this, amount);
        charges.add(charge);
        course.addExternalCharge(charge);
        return charge;
    }

    public List<ExternalServiceCharge> getCharges(TreatmentCourse course) {
        List<ExternalServiceCharge> result = new ArrayList<>();
        for (ExternalServiceCharge c : course.getExternalCharges()) {
            if (c.getHospital() == this) {
                result.add(c);
            }
        }
        return result;
    }

    public String getHospitalId() {
        return hospitalId;
    }

    public String getName() {
        return name;
    }
}
