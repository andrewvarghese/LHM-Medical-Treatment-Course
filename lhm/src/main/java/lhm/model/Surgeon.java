package lhm.model;

import java.time.LocalDate;

/** A practitioner who performs operations. */
public class Surgeon extends Practitioner {

    private final String operationType;

    public Surgeon(String practitionerId, String name, LocalDate dateOfBirth, String phone, String email,
                   String speciality, String operationType) {
        super(practitionerId, name, dateOfBirth, phone, email, speciality);
        this.operationType = operationType;
    }

    public String performOperation(Operation operation) {
        return getName() + " performed " + operation.getDescription() + " (" + operationType + ")";
    }
}
