package lhm.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A member of staff who creates and runs treatment courses. */
public class Practitioner extends Person {

    private final String practitionerId;
    private final String speciality;
    private final List<TreatmentCourse> courses = new ArrayList<>();

    public Practitioner(String practitionerId, String name, LocalDate dateOfBirth, String phone, String email,
                        String speciality) {
        super("PER-" + practitionerId, name, dateOfBirth, phone, email);
        this.practitionerId = practitionerId;
        this.speciality = speciality;
    }

    public String getPractitionerId() { return practitionerId; }
    public String getSpeciality() { return speciality; }
    public List<TreatmentCourse> getCourses() { return Collections.unmodifiableList(courses); }

    public long activeCourseCount() {
        return courses.stream().filter(c -> c.getStatus() == CourseStatus.ACTIVE).count();
    }

    public TreatmentCourse createTreatmentCourse(TreatmentManagementSystem tms, String clientId) {
        return tms.createTreatmentCourse(clientId, practitionerId);
    }

    public double estimateCost(TreatmentManagementSystem tms, String courseId) {
        return tms.estimateCost(courseId);
    }

    public void updateDuration(TreatmentManagementSystem tms, String courseId, LocalDate newEndDate) {
        tms.changeDuration(courseId, newEndDate);
    }

    public void suspendPrescription(TreatmentManagementSystem tms, String prescriptionId) {
        tms.suspendPrescription(prescriptionId);
    }

    public void completeTreatment(TreatmentManagementSystem tms, String courseId, double finalCost, LocalDate date) {
        tms.completeTreatment(courseId, finalCost, date);
    }

    void addCourse(TreatmentCourse course) {
        if (!courses.contains(course)) {
            courses.add(course);
        }
    }
}
