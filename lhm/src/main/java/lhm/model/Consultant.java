package lhm.model;

import java.time.LocalDate;

/** A practitioner who gives consultations. */
public class Consultant extends Practitioner {

    private final String department;

    public Consultant(String practitionerId, String name, LocalDate dateOfBirth, String phone, String email,
                      String speciality, String department) {
        super(practitionerId, name, dateOfBirth, phone, email, speciality);
        this.department = department;
    }

    public String consult(Consultation consultation) {
        return getName() + " held " + consultation.getDescription() + " in " + department;
    }
}
