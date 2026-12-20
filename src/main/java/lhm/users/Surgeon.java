package lhm.users;

/** A specialised practitioner involved in operations. */
public class Surgeon extends Practitioner {

    private final String surgicalSpecialty;

    public Surgeon(String id, String name, String email, String password, String surgicalSpecialty) {
        super(id, name, email, password, "Surgery");
        this.surgicalSpecialty = surgicalSpecialty;
    }

    @Override
    public Role getRole() {
        return Role.SURGEON;
    }

    public String getSurgicalSpecialty() {
        return surgicalSpecialty;
    }
}
