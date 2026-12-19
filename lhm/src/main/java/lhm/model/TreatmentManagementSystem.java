package lhm.model;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lhm.notify.MessageSender;
import lhm.notify.PrescriptionNotification;
import lhm.notify.TreatmentNotification;
import lhm.ocl.Ocl;

/** The system class: the single entry point for Manage Treatment Course. */
public class TreatmentManagementSystem {

    private final Map<String, Client> clients = new LinkedHashMap<>();
    private final Map<String, Practitioner> practitioners = new LinkedHashMap<>();
    private final Map<String, TreatmentCourse> courses = new LinkedHashMap<>();
    private final Clock clock;
    private final MessageSender clientSender;
    private final MessageSender staffSender;
    private int appointmentCounter;
    private int courseCounter;
    private int prescriptionCounter;
    private int repeatCounter;

    public TreatmentManagementSystem(Clock clock, MessageSender clientSender, MessageSender staffSender) {
        this.clock = clock;
        this.clientSender = clientSender;
        this.staffSender = staffSender;
    }

    public void addClient(Client client) { clients.put(client.getClientId(), client); }
    public void addPractitioner(Practitioner p) { practitioners.put(p.getPractitionerId(), p); }
    public List<Client> getClients() { return List.copyOf(clients.values()); }
    public List<Practitioner> getPractitioners() { return List.copyOf(practitioners.values()); }

    public Appointment requestAppointment(String clientId, AppointmentType type) {
        Client client = findClient(clientId);
        if (!(type != null && !practitioners.isEmpty())) {
            throw new IllegalStateException("a type and at least one practitioner are needed");
        }
        String id = String.format("APT-%03d", ++appointmentCounter);
        Appointment appointment = new Appointment(id, LocalDateTime.now(clock), type, client);
        appointment.allocate(allocatePractitioner());
        appointment.confirm();
        notifyClient(client, null, "Your appointment " + id + " is confirmed with "
                + appointment.getPractitioner().getName() + ".");
        return appointment;
    }

    public TreatmentCourse createTreatmentCourse(String clientId, String practitionerId) {
        Client client = findClient(clientId);
        Practitioner practitioner = findPractitioner(practitionerId);
        Appointment appointment = client.getAppointments().stream()
                .filter(a -> a.getStatus() == AppointmentStatus.CONFIRMED && a.getCourse() == null
                        && a.getPractitioner() == practitioner)
                .findFirst().orElse(null);
        Ocl.pre("OCL-25", appointment != null, "the client needs a confirmed, unused appointment");
        LocalDate today = LocalDate.now(clock);
        InsurancePolicy policy = client.getPolicies().isEmpty() ? null : client.getPolicies().get(0);
        TreatmentCourse course = new TreatmentCourse(String.format("TC-%03d", ++courseCounter),
                appointment, practitioner, today, today.plusDays(30), policy);
        courses.put(course.getCourseId(), course);
        return course;
    }

    public MedicalRecord getMedicalRecord(String clientId) {
        return findClient(clientId).getMedicalRecord();
    }

    public void addTreatmentItem(String courseId, TreatmentItem item) {
        findCourse(courseId).addItem(item);
    }

    public void assignPractitioner(String courseId, String practitionerId) {
        findCourse(courseId).assignPractitioner(findPractitioner(practitionerId));
    }

    /** Returns the full estimate, including any insurance surcharge. */
    public double estimateCost(String courseId) {
        TreatmentCourse course = findCourse(courseId);
        Ocl.pre("OCL-26", course.getStatus() == CourseStatus.DRAFT && !course.getItems().isEmpty(),
                "only a draft course with items can be estimated");
        double total = course.calculateTotal();
        InsurancePolicy policy = course.getPolicy();
        if (policy != null) {
            for (TreatmentItem item : course.getItems()) {
                total += item.getCost() * policy.calculateSurcharge(item.getType());
            }
        }
        double cover = policy == null ? 0 : policy.calculateCover(total);
        course.setEstimate(total);
        Ocl.post("OCL-27", course.getEstimatedCost() == total && cover <= total, "the estimate is stored");
        notifyClient(course.getClient(), courseId, String.format(
                "Estimate %.2f; insurance pays %.2f; you pay %.2f.", total, cover, total - cover));
        return total;
    }

    public void recordClientAgreement(String courseId, boolean agreed) {
        TreatmentCourse course = findCourse(courseId);
        Ocl.pre("OCL-28", course.getStatus() == CourseStatus.DRAFT && course.isEstimated(),
                "an estimate must exist before the client decides");
        if (agreed) {
            course.getClient().agreeToEstimate(course);
            course.confirm();
            notifyClient(course.getClient(), courseId, "Your treatment has started.");
            notifyTeam(course, "The client agreed. The course is now active.");
        } else {
            course.cancel();
            notifyTeam(course, "The client rejected the estimate. The course is cancelled.");
        }
        Ocl.post("OCL-29", course.getStatus() == (agreed ? CourseStatus.ACTIVE : CourseStatus.CANCELLED),
                "the status reflects the decision");
    }

    public void changeDuration(String courseId, LocalDate newEndDate) {
        TreatmentCourse course = findCourse(courseId);
        course.changeDuration(newEndDate);
        if (course.getStatus() == CourseStatus.DRAFT && course.isEstimated()) {
            estimateCost(courseId);
        }
        notifyClient(course.getClient(), courseId, "The expected end date is now " + newEndDate + ".");
        notifyTeam(course, "The expected end date is now " + newEndDate + ".");
    }

    public Prescription issuePrescription(String courseId, String medicine, String dosage, boolean repeat) {
        TreatmentCourse course = findCourse(courseId);
        Prescription prescription = new Prescription(String.format("RX-%03d", prescriptionCounter + 1),
                medicine, dosage, repeat, course.getContactPractitioner());
        course.addPrescription(prescription);      // refuses an allergen
        prescriptionCounter++;
        prescription.issue(LocalDate.now(clock));
        notifyPrescription(course, prescription, medicine + " " + dosage + " is ready to collect.");
        return prescription;
    }

    public Prescription generateRepeat(String prescriptionId) {
        Prescription original = findPrescription(prescriptionId);
        TreatmentCourse course = courseOf(original);
        Prescription copy = original.generateRepeat(String.format("RX-R%02d", repeatCounter + 1),
                LocalDate.now(clock));
        course.addPrescription(copy);
        repeatCounter++;            // only a stored repeat uses a number
        notifyPrescription(course, copy, "A repeat prescription is ready to collect.");
        return copy;
    }

    public void suspendPrescription(String prescriptionId) {
        Prescription prescription = findPrescription(prescriptionId);
        prescription.suspend();
        notifyPrescription(courseOf(prescription), prescription, "Your prescription has been suspended.");
    }

    public void cancelPrescription(String prescriptionId) {
        Prescription prescription = findPrescription(prescriptionId);
        prescription.cancel();
        notifyPrescription(courseOf(prescription), prescription, "Your prescription has been cancelled.");
    }

    public void cancelTreatment(String courseId) {
        TreatmentCourse course = findCourse(courseId);
        course.cancel();
        notifyClient(course.getClient(), courseId, "Your treatment course has been cancelled.");
        notifyTeam(course, "The course has been cancelled.");
    }

    public double restartTreatment(String courseId) {
        TreatmentCourse course = findCourse(courseId);
        course.restart();
        notifyClient(course.getClient(), courseId, String.format(
                "Your treatment has restarted. New estimate %.2f.", course.getEstimatedCost()));
        notifyTeam(course, "The course has restarted.");
        return course.getEstimatedCost();
    }

    public void completeTreatment(String courseId, double finalCost, LocalDate date) {
        TreatmentCourse course = findCourse(courseId);
        course.complete(finalCost, date);
        notifyClient(course.getClient(), courseId, String.format(
                "Treatment completed on %s. Final cost %.2f.", date, finalCost));
    }

    public List<TreatmentCourse> getTreatmentList() {
        return List.copyOf(courses.values());
    }

    public boolean sendNotification(String recipientId, String message) {
        if (clients.containsKey(recipientId)) {
            return notifyClient(clients.get(recipientId), null, message);
        }
        Practitioner practitioner = findPractitioner(recipientId);
        return new TreatmentNotification(practitioner, staffSender, null).send(message);
    }

    private Practitioner allocatePractitioner() {
        return new ArrayList<>(practitioners.values()).stream()
                .min(Comparator.comparingLong(Practitioner::activeCourseCount)
                        .thenComparing(Practitioner::getPractitionerId))
                .orElseThrow();
    }

    private Client findClient(String id) {
        if (!(clients.containsKey(id))) {
            throw new IllegalArgumentException("unknown client " + id);
        }
        return clients.get(id);
    }

    private Practitioner findPractitioner(String id) {
        if (!(practitioners.containsKey(id))) {
            throw new IllegalArgumentException("unknown practitioner " + id);
        }
        return practitioners.get(id);
    }

    private TreatmentCourse findCourse(String id) {
        if (!(courses.containsKey(id))) {
            throw new IllegalArgumentException("unknown course " + id);
        }
        return courses.get(id);
    }

    private Prescription findPrescription(String id) {
        Prescription found = courses.values().stream()
                .flatMap(c -> c.getPrescriptions().stream())
                .filter(p -> p.getPrescriptionId().equals(id))
                .findFirst().orElse(null);
        if (!(found != null)) {
            throw new IllegalArgumentException("unknown prescription " + id);
        }
        return found;
    }

    private TreatmentCourse courseOf(Prescription prescription) {
        return courses.values().stream()
                .filter(c -> c.getPrescriptions().contains(prescription))
                .findFirst().orElseThrow();
    }

    private boolean notifyClient(Client client, String courseId, String message) {
        return new TreatmentNotification(client, clientSender, courseId).send(message);
    }

    private void notifyTeam(TreatmentCourse course, String message) {
        for (Practitioner p : course.getTeam()) {
            new TreatmentNotification(p, staffSender, course.getCourseId()).send(message);
        }
    }

    private void notifyPrescription(TreatmentCourse course, Prescription prescription, String message) {
        new PrescriptionNotification(course.getClient(), clientSender, prescription.getPrescriptionId())
                .send(message);
    }
}
