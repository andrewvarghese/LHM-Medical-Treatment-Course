package lhm.model;

import java.time.LocalDateTime;
import lhm.ocl.Ocl;

/** A walk-in or online request that begins a treatment course. */
public class Appointment {

    private final String appointmentId;
    private final LocalDateTime dateTime;
    private final AppointmentType type;
    private final Client client;
    private AppointmentStatus status = AppointmentStatus.REQUESTED;
    private Practitioner practitioner;
    private TreatmentCourse course;

    Appointment(String appointmentId, LocalDateTime dateTime, AppointmentType type, Client client) {
        this.appointmentId = appointmentId;
        this.dateTime = dateTime;
        this.type = type;
        this.client = client;
        client.addAppointment(this);
    }

    void allocate(Practitioner allocated) { this.practitioner = allocated; }

    public void confirm() {
        if (!(status == AppointmentStatus.REQUESTED && practitioner != null)) {
            throw new IllegalStateException(
                    "only a requested appointment with a practitioner can be confirmed");
        }
        status = AppointmentStatus.CONFIRMED;
    }

    public void cancel() {
        if (!(status != AppointmentStatus.CANCELLED && course == null)) {
            throw new IllegalStateException("a cancelled or used appointment cannot be cancelled");
        }
        status = AppointmentStatus.CANCELLED;
    }

    void attachCourse(TreatmentCourse newCourse) {
        Ocl.pre("OCL-10", course == null, "an appointment can start only one course");
        course = newCourse;
    }

    public String getAppointmentId() { return appointmentId; }
    public LocalDateTime getDateTime() { return dateTime; }
    public AppointmentType getType() { return type; }
    public Client getClient() { return client; }
    public AppointmentStatus getStatus() { return status; }
    public Practitioner getPractitioner() { return practitioner; }
    public TreatmentCourse getCourse() { return course; }
}
