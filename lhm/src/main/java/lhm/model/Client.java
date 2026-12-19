package lhm.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A person who receives treatment. */
public final class Client extends Person {

    private final String clientId;
    private final String address;
    private final MedicalRecord medicalRecord;
    private final List<Appointment> appointments = new ArrayList<>();
    private final List<InsurancePolicy> policies = new ArrayList<>();
    private final List<TreatmentCourse> courses = new ArrayList<>();

    public Client(String clientId, String name, LocalDate dateOfBirth, String phone, String email, String address) {
        super("PER-" + clientId, name, dateOfBirth, phone, email);
        this.clientId = clientId;
        this.address = address;
        this.medicalRecord = new MedicalRecord("MR-" + clientId, this);   // composition
    }

    public String getClientId() { return clientId; }
    public String getAddress() { return address; }
    public MedicalRecord getMedicalRecord() { return medicalRecord; }
    public List<Appointment> getAppointments() { return Collections.unmodifiableList(appointments); }
    public List<InsurancePolicy> getPolicies() { return Collections.unmodifiableList(policies); }
    public List<TreatmentCourse> viewTreatments() { return Collections.unmodifiableList(courses); }

    public void agreeToEstimate(TreatmentCourse course) {
        if (course.getClient() != this) {
            throw new IllegalArgumentException(
                    "course " + course.getCourseId() + " belongs to another client");
        }
        course.recordAgreement(true);
    }

    void addAppointment(Appointment appointment) { appointments.add(appointment); }
    void addPolicy(InsurancePolicy policy) { policies.add(policy); }
    void addCourse(TreatmentCourse course) { courses.add(course); }
}
