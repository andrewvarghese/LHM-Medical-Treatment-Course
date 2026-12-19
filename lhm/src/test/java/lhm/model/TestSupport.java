package lhm.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lhm.ocl.ConstraintViolationException;
import org.junit.jupiter.api.function.Executable;

/** Shared fixtures for the model tests. */
final class TestSupport {

    static final LocalDate START = LocalDate.of(2026, 11, 2);

    static void assertViolation(String id, Executable action) {
        ConstraintViolationException e = assertThrows(ConstraintViolationException.class, action);
        assertEquals(id, e.getConstraintId());
    }

    static Client client() {
        Client c = new Client("C900", "Test Client", LocalDate.of(1990, 1, 1), "07700 900900",
                "client@example.test", "1 Test Street");
        c.getMedicalRecord().addAllergy("penicillin");
        return c;
    }

    static Practitioner practitioner(String id) {
        return new Practitioner(id, "Dr " + id, LocalDate.of(1980, 1, 1), "07700 900901",
                id + "@lhm.example", "General");
    }

    static Appointment appointment(Client client, Practitioner practitioner) {
        Appointment a = new Appointment("APT-T", LocalDateTime.of(2026, 11, 2, 9, 0), AppointmentType.ONLINE, client);
        a.allocate(practitioner);
        a.confirm();
        return a;
    }

    static TreatmentCourse draft() {
        Practitioner p = practitioner("P900");
        return new TreatmentCourse("TC-T", appointment(client(), p), p, START, START.plusDays(30), null);
    }

    static TreatmentItem item() {
        return new Consultation("I-T", "Check-up", 60, 30);
    }

    static TreatmentCourse active() {
        TreatmentCourse c = draft();
        c.addItem(item());
        c.setEstimate(60);
        c.getClient().agreeToEstimate(c);
        c.confirm();
        return c;
    }
}
