package lhm.model;

import static lhm.model.TestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Unit tests for the smaller domain classes. */
class RulesTest {

    private static final LocalDate DOB = LocalDate.of(1980, 1, 1);

    @Test @DisplayName("PE-01 a person needs a name and a phone or an email (OCL-01)")
    void person() {
        assertViolation("OCL-01", () -> new Client("C", " ", DOB, "1", "a@example.test", "x"));
        assertViolation("OCL-01", () -> new Client("C", "N", DOB, "  ", " ", "x"));
        assertDoesNotThrow(() -> new Client("C", "N", DOB, "07700 900000", null, "x"));
    }

    @Test @DisplayName("PE-02 surgeons and consultants are practitioners and persons")
    void inheritance() {
        Person surgeon = new Surgeon("P", "Mr S", DOB, "1", "", "Surgery", "Knee");
        Practitioner consultant = new Consultant("Q", "Dr C", DOB, "1", "", "Cardiology", "Heart");
        assertInstanceOf(Practitioner.class, surgeon);
        assertInstanceOf(Person.class, consultant);
    }

    @ParameterizedTest(name = "rate {0}, {1} minutes = {2}")
    @CsvSource({"60, 30, 60", "60, 45, 90", "45, 1, 1.5"})
    @DisplayName("TI-01 consultation price depends on time")
    void consultation(double rate, int minutes, double expected) {
        assertEquals(expected, new Consultation("c", "c", rate, minutes).getCost(), 0.001);
    }

    @ParameterizedTest(name = "{0} minutes")
    @ValueSource(ints = {0, -30})
    @DisplayName("TI-04 a consultation must last more than zero minutes")
    void consultationDuration(int minutes) {
        assertThrows(IllegalArgumentException.class, () -> new Consultation("c", "c", 60, minutes));
    }

    @ParameterizedTest(name = "theatre {0} = {1}")
    @CsvSource({"true, 350", "false, 100"})
    @DisplayName("TI-02 the theatre fee applies only when a theatre is needed")
    void operation(boolean theatre, double expected) {
        assertEquals(expected, new Operation("o", "o", 100, theatre).getCost(), 0.001);
    }

    @Test @DisplayName("TI-03 each item type prices itself; a cost must not be negative (OCL-02)")
    void items() {
        TreatmentItem jab = new Vaccination("v", "v", 30, "Flu");
        assertEquals(50.0, jab.getCost(), 0.001);
        assertEquals(ItemType.VACCINATION, jab.getType());
        assertViolation("OCL-02", () -> new Operation("o", "o", -0.01, false));
        assertViolation("OCL-02", () -> new Operation("o", "o", Double.POSITIVE_INFINITY, false));
        assertDoesNotThrow(() -> new Operation("o", "o", 0, false));
    }

    @ParameterizedTest(name = "bill {0}, cover {1}")
    @CsvSource({"0, 0", "1999.99, 1999.99", "2000, 2000", "2000.01, 2000"})
    @DisplayName("IP-01 insurance cover is capped at the limit (OCL-24)")
    void cover(double total, double expected) {
        InsurancePolicy policy = new InsurancePolicy("P", "Ins", 2000, 0.10, client());
        assertEquals(expected, policy.calculateCover(total), 0.001);
        assertEquals(0.10, policy.calculateSurcharge(ItemType.OPERATION));
        assertEquals(0.0, policy.calculateSurcharge(ItemType.CONSULTATION));
    }

    @ParameterizedTest(name = "limit {0}, rate {1}")
    @CsvSource({"-1, 0", "100, -0.01", "100, 1.01", "Infinity, 0"})
    @DisplayName("IP-02 policy figures out of range are refused (OCL-03)")
    void policyRange(double limit, double rate) {
        assertViolation("OCL-03", () -> new InsurancePolicy("P", "I", limit, rate, client()));
    }

    @Test @DisplayName("MR-01 history entries are dated and can be read for a time interval")
    void history() {
        MedicalRecord r = client().getMedicalRecord();
        r.addEntry(START.minusDays(1), "before");
        r.addEntry(START, "first");
        r.addEntry(START.plusDays(5), "last");
        assertEquals(2, r.getHistory(START, START.plusDays(5)).size());
        assertEquals(START.plusDays(5), r.getLastUpdated());
        assertThrows(IllegalStateException.class, () -> r.addEntry(null, "x"));
    }

    @Test @DisplayName("MR-02 an allergy with no conflict changes no prescription (OCL-11)")
    void noConflict() {
        TreatmentCourse c = draft();
        c.addPrescription(prescription("1", "Ibuprofen", c));
        assertTrue(c.getClient().getMedicalRecord().addAllergy("aspirin").isEmpty());
        assertEquals(PrescriptionStatus.PENDING, c.getPrescriptions().get(0).getStatus());
    }

    @Test @DisplayName("MR-03 a new allergy cancels the prescriptions still in use (OCL-11, OCL-08)")
    void conflict() {
        TreatmentCourse c = active();
        Prescription pending = prescription("1", "Ibuprofen", c);
        Prescription issued = prescription("2", " IBUPROFEN ", c);
        Prescription suspended = prescription("3", "ibuprofen", c);
        Prescription cancelled = prescription("4", "Ibuprofen", c);
        Prescription unrelated = prescription("5", "Paracetamol", c);
        for (Prescription p : List.of(pending, issued, suspended, cancelled, unrelated)) {
            c.addPrescription(p);
        }
        issued.issue(START);
        suspended.issue(START);
        suspended.suspend();
        cancelled.cancel();
        unrelated.issue(START);
        assertEquals(List.of(pending, issued, suspended), c.getClient().getMedicalRecord().addAllergy("Ibuprofen "));
        assertEquals(PrescriptionStatus.ACTIVE, unrelated.getStatus());
        assertDoesNotThrow(() -> c.complete(60, START));
    }

    private static Prescription prescription(String id, String medicine, TreatmentCourse c) {
        return new Prescription(id, medicine, "1", false, c.getContactPractitioner());
    }

    @Test @DisplayName("RX-01 prescription life cycle: suspend and repeat need an active prescription (OCL-22, OCL-23)")
    void prescriptionLifeCycle() {
        Practitioner p = practitioner("P1");
        Prescription pending = new Prescription("RX", "Ibuprofen", "400mg", false, p);
        assertViolation("OCL-22", pending::suspend);
        assertViolation("OCL-23", () -> pending.generateRepeat("R1", START));
        pending.issue(START);
        Prescription repeat = pending.generateRepeat("R2", START);
        assertTrue(repeat.isRepeat());
        assertEquals(PrescriptionStatus.ACTIVE, repeat.getStatus());
        pending.suspend();
        assertViolation("OCL-23", () -> pending.generateRepeat("R3", START));
        pending.cancel();
        assertThrows(IllegalStateException.class, pending::cancel);
    }

    @Test @DisplayName("AP-01 an appointment is confirmed once it has a practitioner")
    void appointmentStates() {
        Appointment a = new Appointment("A", LocalDateTime.of(2026, 11, 2, 9, 0), AppointmentType.WALK_IN, client());
        assertThrows(IllegalStateException.class, a::confirm);
        assertEquals(AppointmentStatus.CONFIRMED, appointment(client(), practitioner("P1")).getStatus());
        assertThrows(IllegalStateException.class, () -> draft().getAppointment().cancel());
    }
}
