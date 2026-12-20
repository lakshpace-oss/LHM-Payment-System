package lhm.users;

/** A specialised practitioner who gives consultations. */
public class Consultant extends Practitioner {

    private final String department;

    public Consultant(String id, String name, String email, String password, String department) {
        super(id, name, email, password, "Consultancy");
        this.department = department;
    }

    @Override
    public Role getRole() {
        return Role.CONSULTANT;
    }

    public String getDepartment() {
        return department;
    }
}
