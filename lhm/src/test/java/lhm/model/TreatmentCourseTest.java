package lhm.model;

import static lhm.model.TestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TreatmentCourseTest {

    @Test @DisplayName("TC-01 a new course is a draft and both sides of its associations are set (OCL-04)")
    void newCourse() {
        TreatmentCourse c = draft();
        assertEquals(CourseStatus.DRAFT, c.getStatus());
        assertTrue(c.getTeam().contains(c.getContactPractitioner()));
        assertTrue(c.getContactPractitioner().getCourses().contains(c));
        assertTrue(c.getClient().viewTreatments().contains(c));
    }

    @Test @DisplayName("TC-02 the end date must be after the start date (OCL-05)")
    void badDates() {
        Practitioner p = practitioner("P1");
        Appointment a = appointment(client(), p);
        assertViolation("OCL-05", () -> new TreatmentCourse("X", a, p, START, START, null));
    }

    @Test @DisplayName("TC-03 another client's policy is refused (OCL-09)")
    void foreignPolicy() {
        Practitioner p = practitioner("P1");
        InsurancePolicy other = new InsurancePolicy("X", "Ins", 100, 0, client());
        assertViolation("OCL-09", () -> new TreatmentCourse("X", appointment(client(), p), p,
                START, START.plusDays(1), other));
    }

    @Test @DisplayName("TC-04 one appointment starts only one course (OCL-10)")
    void oneCourse() {
        TreatmentCourse c = draft();
        assertViolation("OCL-10", () -> new TreatmentCourse("X", c.getAppointment(),
                c.getContactPractitioner(), START, START.plusDays(1), null));
    }

    @Test @DisplayName("TC-05 items are added once, to a draft only, and the estimate is dropped (OCL-12, OCL-13)")
    void addItem() {
        TreatmentCourse c = draft();
        TreatmentItem i = item();
        c.addItem(i);
        assertEquals(1, c.getItems().size());
        c.setEstimate(60);
        c.addItem(item());
        assertFalse(c.isEstimated());
        assertViolation("OCL-12", () -> c.addItem(i));
        assertViolation("OCL-12", () -> active().addItem(item()));
        assertThrows(UnsupportedOperationException.class, () -> c.getItems().add(item()));
    }

    @Test @DisplayName("TC-06 a practitioner joins the team once (OCL-14)")
    void team() {
        TreatmentCourse c = draft();
        Practitioner extra = practitioner("P2");
        c.assignPractitioner(extra);
        assertTrue(extra.getCourses().contains(c));
        assertViolation("OCL-14", () -> c.assignPractitioner(extra));
    }

    @Test @DisplayName("TC-07 the total is the sum of the item costs")
    void total() {
        TreatmentCourse c = draft();
        c.addItem(new Operation("1", "Op", 1000, true));
        c.addItem(new Consultation("2", "Review", 60, 45));
        c.addItem(new Vaccination("3", "Jab", 30, "Flu"));
        assertEquals(1390.00, c.calculateTotal(), 0.001);
    }

    @ParameterizedTest(name = "offset {0} days")
    @ValueSource(ints = {0, -1})
    @DisplayName("TC-08 an end date on or before the start is refused (OCL-15)")
    void durationBoundary(int days) {
        TreatmentCourse c = draft();
        assertViolation("OCL-15", () -> c.changeDuration(START.plusDays(days)));
        c.changeDuration(START.plusDays(1));
        assertEquals(START.plusDays(1), c.getExpectedEndDate());
    }

    @Test @DisplayName("TC-09 a course starts only with items, an estimate and agreement (OCL-16, OCL-06)")
    void confirm() {
        TreatmentCourse c = draft();
        assertViolation("OCL-16", c::confirm);
        c.addItem(item());
        assertViolation("OCL-16", c::confirm);
        c.setEstimate(60);
        assertViolation("OCL-16", c::confirm);
        assertEquals(CourseStatus.ACTIVE, active().getStatus());
    }

    @Test @DisplayName("TC-10 an agreement without an estimate cannot start a course (OCL-16)")
    void agreementWithoutEstimate() {
        TreatmentCourse c = draft();
        c.addItem(item());
        c.getClient().agreeToEstimate(c);
        assertViolation("OCL-16", c::confirm);
    }

    @Test @DisplayName("TC-11 an open course is cancelled once (OCL-17)")
    void cancel() {
        TreatmentCourse c = active();
        c.cancel();
        assertEquals(CourseStatus.CANCELLED, c.getStatus());
        assertViolation("OCL-17", c::cancel);
    }

    @Test @DisplayName("TC-12 restart adds the fee, but only after an agreed estimate (OCL-18, OCL-19)")
    void restart() {
        TreatmentCourse c = active();
        c.cancel();
        c.restart();
        assertEquals(110.00, c.getEstimatedCost(), 0.001);
        assertEquals(CourseStatus.ACTIVE, c.getStatus());
        TreatmentCourse never = draft();
        never.cancel();
        assertViolation("OCL-18", never::restart);
    }

    @Test @DisplayName("TC-13 completion records the results; invalid values are refused (OCL-20, OCL-07)")
    void complete() {
        TreatmentCourse c = active();
        assertViolation("OCL-20", () -> c.complete(-0.01, START));
        assertViolation("OCL-20", () -> c.complete(10, START.minusDays(1)));
        assertViolation("OCL-20", () -> c.complete(Double.POSITIVE_INFINITY, START));
        assertViolation("OCL-20", () -> draft().complete(10, START));
        c.complete(0, START);
        assertEquals(CourseStatus.COMPLETED, c.getStatus());
        assertEquals(0.0, c.getFinalCost());
    }

    @Test @DisplayName("TC-14 an allergen, or an incomplete prescription, is refused (OCL-21)")
    void prescriptions() {
        TreatmentCourse c = draft();
        Practitioner p = c.getContactPractitioner();
        assertViolation("OCL-21", () -> c.addPrescription(new Prescription("1", " PENICILLIN", "1", false, p)));
        assertViolation("OCL-21", () -> c.addPrescription(new Prescription("2", "Ibuprofen", " ", false, p)));
        assertViolation("OCL-21", () -> c.addPrescription(null));
        c.addPrescription(new Prescription("3", "Ibuprofen", "1", false, p));
        assertEquals(1, c.getPrescriptions().size());
    }
}
