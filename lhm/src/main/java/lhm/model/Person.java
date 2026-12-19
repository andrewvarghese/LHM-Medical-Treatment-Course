package lhm.model;

import java.time.LocalDate;
import lhm.notify.ContactDetails;
import lhm.notify.Recipient;
import lhm.ocl.Ocl;

/** Common details of everybody the system knows. */
public abstract class Person implements Recipient {

    private final String personId;
    private final String name;
    private final LocalDate dateOfBirth;
    private final String phone;
    private final String email;

    protected Person(String personId, String name, LocalDate dateOfBirth, String phone, String email) {
        this.personId = personId;
        this.name = name == null ? "" : name;
        this.dateOfBirth = dateOfBirth;
        this.phone = phone == null ? "" : phone;
        this.email = email == null ? "" : email;
        checkInvariants();
    }

    private void checkInvariants() {
        Ocl.inv("OCL-01", !name.isBlank() && (!email.isBlank() || !phone.isBlank()),
                "a person has a name and at least an email or a phone number");
    }

    public String getPersonId() { return personId; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }

    @Override
    public String getName() { return name; }

    @Override
    public ContactDetails getContactDetails() { return new ContactDetails(email, phone); }
}
