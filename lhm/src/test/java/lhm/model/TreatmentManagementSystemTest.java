package lhm.model;

import static lhm.model.TestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import lhm.data.SeedData;
import lhm.notify.RecordingSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Integration tests: the use case through the system class, with the seed data. */
class TreatmentManagementSystemTest {

    private final RecordingSender email = new RecordingSender("EMAIL");
    private final RecordingSender sms = new RecordingSender("SMS");
    private TreatmentManagementSystem tms;

    @BeforeEach
    void setUp() {
        tms = new TreatmentManagementSystem(
                Clock.fixed(Instant.parse("2026-11-02T09:00:00Z"), ZoneOffset.UTC), email, sms);
        SeedData.load(tms);
    }

    private TreatmentCourse draftFor(String clientId) {
        tms.requestAppointment(clientId, AppointmentType.ONLINE);
        return tms.createTreatmentCourse(clientId, "P001");
    }

    private TreatmentCourse activeFor(String clientId) {
        TreatmentCourse c = draftFor(clientId);
        tms.addTreatmentItem(c.getCourseId(), new Vaccination("V", "Jab", 25, "Flu"));
        tms.estimateCost(c.getCourseId());
        tms.recordClientAgreement(c.getCourseId(), true);
        return c;
    }

    @Test @DisplayName("TMS-01 an appointment is confirmed, a practitioner is allocated and the client told")
    void request() {
        Appointment a = tms.requestAppointment("C001", AppointmentType.WALK_IN);
        assertEquals("P001", a.getPractitioner().getPractitionerId());
        assertTrue(email.last().contains(a.getAppointmentId()));
        activeFor("C002");
        assertEquals("P002", tms.requestAppointment("C003", AppointmentType.ONLINE)
                .getPractitioner().getPractitionerId(), "the least busy practitioner is chosen");
    }

    @Test @DisplayName("TMS-02 a course needs a confirmed, unused appointment (OCL-25)")
    void create() {
        assertViolation("OCL-25", () -> tms.createTreatmentCourse("C001", "P001"));
        assertEquals(CourseStatus.DRAFT, draftFor("C001").getStatus());
        assertViolation("OCL-25", () -> tms.createTreatmentCourse("C001", "P001"));
    }

    @Test @DisplayName("TMS-03 insured estimate: surcharge on operations, cover capped (OCL-26, OCL-27)")
    void insured() {
        TreatmentCourse c = draftFor("C001");
        assertViolation("OCL-26", () -> tms.estimateCost(c.getCourseId()));
        tms.addTreatmentItem(c.getCourseId(), new Operation("O", "Knee", 1800, true));
        tms.addTreatmentItem(c.getCourseId(), new Consultation("C", "Review", 60, 45));
        assertEquals(2345.00, tms.estimateCost(c.getCourseId()), 0.001);
        assertTrue(email.last().contains("you pay 345.00"));
    }

    @Test @DisplayName("TMS-04 self-paying estimate")
    void selfPaying() {
        TreatmentCourse c = draftFor("C003");
        tms.addTreatmentItem(c.getCourseId(), new Vaccination("V", "Jab", 25, "Flu"));
        assertEquals(45.00, tms.estimateCost(c.getCourseId()), 0.001);
    }

    @Test @DisplayName("TMS-05 agreement starts the course; no decision without an estimate (OCL-28, OCL-29)")
    void agreed() {
        TreatmentCourse early = draftFor("C001");
        assertViolation("OCL-28", () -> tms.recordClientAgreement(early.getCourseId(), true));
        TreatmentCourse c = activeFor("C003");
        assertEquals(CourseStatus.ACTIVE, c.getStatus());
        assertTrue(sms.last().contains("now active"));
    }

    @Test @DisplayName("TMS-06 flow A1: a rejected estimate cancels the course (OCL-29)")
    void rejected() {
        TreatmentCourse c = draftFor("C002");
        tms.addTreatmentItem(c.getCourseId(), item());
        tms.estimateCost(c.getCourseId());
        tms.recordClientAgreement(c.getCourseId(), false);
        assertEquals(CourseStatus.CANCELLED, c.getStatus());
        assertTrue(sms.last().contains("rejected"));
    }

    @Test @DisplayName("TMS-07 a free course can be estimated at zero and agreed (OCL-28)")
    void zeroEstimate() {
        TreatmentCourse c = draftFor("C002");
        tms.addTreatmentItem(c.getCourseId(), new Consultation("F", "Free check", 0, 30));
        assertEquals(0.0, tms.estimateCost(c.getCourseId()), 0.001);
        tms.recordClientAgreement(c.getCourseId(), true);
        assertEquals(CourseStatus.ACTIVE, c.getStatus());
    }

    @Test @DisplayName("TMS-08 flows A3 and A4: an extra practitioner and a new duration")
    void teamAndDuration() {
        TreatmentCourse c = draftFor("C001");
        tms.addTreatmentItem(c.getCourseId(), item());
        tms.assignPractitioner(c.getCourseId(), "P002");
        tms.changeDuration(c.getCourseId(), START.plusDays(60));
        assertEquals(2, c.getTeam().size());
        assertTrue(sms.last().contains("end date"));
    }

    @Test @DisplayName("TMS-09 flows A2 and A6: allergy refused; repeat, suspend and cancel a prescription")
    void prescriptions() {
        String id = activeFor("C001").getCourseId();
        assertViolation("OCL-21", () -> tms.issuePrescription(id, "Penicillin", "1", false));
        Prescription rx = tms.issuePrescription(id, "Ibuprofen", "400mg", false);
        assertEquals("RX-001", rx.getPrescriptionId());
        assertEquals("RX-R01", tms.generateRepeat("RX-001").getPrescriptionId());
        tms.suspendPrescription("RX-001");
        assertEquals(PrescriptionStatus.SUSPENDED, rx.getStatus());
        tms.cancelPrescription("RX-001");
        assertEquals(PrescriptionStatus.CANCELLED, rx.getStatus());
    }

    @Test @DisplayName("TMS-10 flow A5: cancel, then restart with a fee")
    void restart() {
        String id = activeFor("C003").getCourseId();
        tms.cancelTreatment(id);
        assertEquals(95.00, tms.restartTreatment(id), 0.001);
    }

    @Test @DisplayName("TMS-11 completion records the results and the course appears in the list")
    void complete() {
        TreatmentCourse c = activeFor("C003");
        tms.completeTreatment(c.getCourseId(), 45, START.plusDays(3));
        assertEquals(45.0, c.getFinalCost());
        assertEquals(1, tms.getTreatmentList().size());
    }

    @Test @DisplayName("TMS-12 unknown identifiers are refused, and clients are emailed while staff are texted")
    void unknownAndChannels() {
        assertThrows(IllegalArgumentException.class, () -> tms.getMedicalRecord("C999"));
        assertThrows(IllegalArgumentException.class, () -> tms.suspendPrescription("RX-999"));
        assertTrue(tms.sendNotification("C001", "Hello"));
        assertTrue(tms.sendNotification("P001", "Hello"));
        assertEquals(1, email.sent().size());
        assertEquals(1, sms.sent().size());
    }
}
