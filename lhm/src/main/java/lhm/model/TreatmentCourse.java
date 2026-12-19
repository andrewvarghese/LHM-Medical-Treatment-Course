package lhm.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lhm.ocl.Ocl;

/** A treatment course; it controls its own items, team and life cycle. */
public class TreatmentCourse {

    public static final double RESTART_FEE = 50.00;

    private final String courseId;
    private final Client client;
    private final Appointment appointment;
    private final Practitioner contactPractitioner;
    private final List<Practitioner> team = new ArrayList<>();
    private final List<TreatmentItem> items = new ArrayList<>();
    private final List<Prescription> prescriptions = new ArrayList<>();
    private final List<ClinicalReport> reports = new ArrayList<>();
    private final LocalDate startDate;
    private LocalDate expectedEndDate;
    private LocalDate completionDate;
    private double estimatedCost;
    private Double finalCost;
    private boolean estimated;          // true once an estimate exists, even one of zero
    private boolean estimateAgreed;
    private CourseStatus status = CourseStatus.DRAFT;
    private final InsurancePolicy policy;

    TreatmentCourse(String courseId, Appointment appointment, Practitioner contactPractitioner,
                    LocalDate startDate, LocalDate expectedEndDate, InsurancePolicy policy) {
        this.courseId = courseId;
        this.appointment = appointment;
        this.client = appointment.getClient();
        this.contactPractitioner = contactPractitioner;
        this.startDate = startDate;
        this.expectedEndDate = expectedEndDate;
        this.policy = policy;
        team.add(contactPractitioner);
        checkInvariants();
        appointment.attachCourse(this);
        client.addCourse(this);
        contactPractitioner.addCourse(this);
    }

    private void checkInvariants() {
        boolean started = status == CourseStatus.ACTIVE || status == CourseStatus.COMPLETED;
        Ocl.inv("OCL-04", team.contains(contactPractitioner), "the contact practitioner is in the team");
        Ocl.inv("OCL-05", expectedEndDate.isAfter(startDate), "a course ends after it starts");
        Ocl.inv("OCL-06", Ocl.implies(started, estimateAgreed && !items.isEmpty()),
                "a started course has an agreed estimate and at least one item");
        Ocl.inv("OCL-07", Ocl.implies(status == CourseStatus.COMPLETED, finalCost != null && completionDate != null),
                "a completed course records its cost and date");
        Ocl.inv("OCL-08", prescriptions.stream()
                .filter(p -> p.getStatus() != PrescriptionStatus.CANCELLED)
                .noneMatch(p -> client.getMedicalRecord().hasAllergy(p.getMedicine())),
                "no prescription in use may contain a known allergen");
        Ocl.inv("OCL-09", policy == null || client.getPolicies().contains(policy),
                "the policy belongs to the course's client");
    }

    public void addItem(TreatmentItem item) {
        Ocl.pre("OCL-12", status == CourseStatus.DRAFT && item != null && !items.contains(item),
                "an item can only be added once, to a draft course");
        int before = items.size();
        items.add(item);
        estimatedCost = 0;          // any earlier estimate is now out of date
        estimated = false;
        estimateAgreed = false;
        Ocl.post("OCL-13", items.size() == before + 1 && !estimated && !estimateAgreed,
                "the item list grows by one and any old estimate is dropped");
        checkInvariants();
    }

    public void assignPractitioner(Practitioner practitioner) {
        Ocl.pre("OCL-14", practitioner != null && !team.contains(practitioner)
                && (status == CourseStatus.DRAFT || status == CourseStatus.ACTIVE),
                "a new practitioner can join an open course once");
        team.add(practitioner);
        practitioner.addCourse(this);
        checkInvariants();
    }

    public double calculateTotal() {
        double total = 0;
        for (TreatmentItem item : items) {
            total += item.getCost();
        }
        return total;
    }

    public void changeDuration(LocalDate newEndDate) {
        Ocl.pre("OCL-15", (status == CourseStatus.DRAFT || status == CourseStatus.ACTIVE)
                && newEndDate != null && newEndDate.isAfter(startDate),
                "an open course needs an end date after its start");
        expectedEndDate = newEndDate;
        checkInvariants();
    }

    public void confirm() {
        Ocl.pre("OCL-16", status == CourseStatus.DRAFT && estimated && estimateAgreed && !items.isEmpty(),
                "a draft course with items and an agreed estimate can start");
        status = CourseStatus.ACTIVE;
        checkInvariants();
    }

    public void cancel() {
        Ocl.pre("OCL-17", status == CourseStatus.DRAFT || status == CourseStatus.ACTIVE,
                "only a draft or active course can be cancelled");
        status = CourseStatus.CANCELLED;
        checkInvariants();
    }

    public void restart() {
        Ocl.pre("OCL-18", status == CourseStatus.CANCELLED && estimateAgreed,
                "only a cancelled course that had been agreed can restart");
        double before = estimatedCost;
        estimatedCost += RESTART_FEE;
        status = CourseStatus.ACTIVE;
        Ocl.post("OCL-19", status == CourseStatus.ACTIVE && estimatedCost == before + RESTART_FEE,
                "the course is active and the restart fee is added");
        checkInvariants();
    }

    public void complete(double cost, LocalDate date) {
        Ocl.pre("OCL-20", status == CourseStatus.ACTIVE && Double.isFinite(cost) && cost >= 0
                && date != null && !date.isBefore(startDate),
                "an active course needs a valid final cost and date");
        finalCost = cost;
        completionDate = date;
        status = CourseStatus.COMPLETED;
        checkInvariants();
    }

    public void addPrescription(Prescription prescription) {
        Ocl.pre("OCL-21", prescription != null && hasText(prescription.getMedicine())
                && hasText(prescription.getDosage())
                && (status == CourseStatus.DRAFT || status == CourseStatus.ACTIVE)
                && !client.getMedicalRecord().hasAllergy(prescription.getMedicine()),
                "a named medicine and dosage, an open course and no known allergen are needed");
        prescriptions.add(prescription);
        checkInvariants();
    }

    public void addReport(ClinicalReport report) {
        if (report == null) {
            throw new IllegalArgumentException("a report is required");
        }
        reports.add(report);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    void recordAgreement(boolean agreed) { estimateAgreed = agreed; }

    void setEstimate(double estimate) {
        estimatedCost = estimate;
        estimated = true;
        checkInvariants();
    }

    public String getCourseId() { return courseId; }
    public Client getClient() { return client; }
    public Appointment getAppointment() { return appointment; }
    public Practitioner getContactPractitioner() { return contactPractitioner; }
    public List<Practitioner> getTeam() { return Collections.unmodifiableList(team); }
    public List<TreatmentItem> getItems() { return Collections.unmodifiableList(items); }
    public List<Prescription> getPrescriptions() { return Collections.unmodifiableList(prescriptions); }
    public List<ClinicalReport> getReports() { return Collections.unmodifiableList(reports); }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getExpectedEndDate() { return expectedEndDate; }
    public LocalDate getCompletionDate() { return completionDate; }
    public double getEstimatedCost() { return estimatedCost; }
    public Double getFinalCost() { return finalCost; }
    public boolean isEstimated() { return estimated; }
    public boolean isEstimateAgreed() { return estimateAgreed; }
    public CourseStatus getStatus() { return status; }
    public InsurancePolicy getPolicy() { return policy; }
}
