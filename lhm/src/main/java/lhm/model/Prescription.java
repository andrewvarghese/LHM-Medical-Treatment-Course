package lhm.model;

import java.time.LocalDate;
import lhm.ocl.Ocl;

/** A prescription or repeat prescription. */
public class Prescription {

    private final String prescriptionId;
    private final String medicine;
    private final String dosage;
    private final boolean repeat;
    private final Practitioner issuedBy;
    private PrescriptionStatus status = PrescriptionStatus.PENDING;
    private LocalDate issueDate;

    public Prescription(String prescriptionId, String medicine, String dosage, boolean repeat,
                        Practitioner issuedBy) {
        this.prescriptionId = prescriptionId;
        this.medicine = medicine;
        this.dosage = dosage;
        this.repeat = repeat;
        this.issuedBy = issuedBy;
    }

    public void issue(LocalDate date) {
        if (!(status == PrescriptionStatus.PENDING)) {
            throw new IllegalStateException("only a pending prescription can be issued");
        }
        status = PrescriptionStatus.ACTIVE;
        issueDate = date;
    }

    public void suspend() {
        Ocl.pre("OCL-22", status == PrescriptionStatus.ACTIVE,
                "only an active prescription can be suspended");
        status = PrescriptionStatus.SUSPENDED;
    }

    public void cancel() {
        if (!(status != PrescriptionStatus.CANCELLED)) {
            throw new IllegalStateException("it is already cancelled");
        }
        status = PrescriptionStatus.CANCELLED;
    }

    public Prescription generateRepeat(String newId, LocalDate date) {
        Ocl.pre("OCL-23", status == PrescriptionStatus.ACTIVE,
                "repeats come from active prescriptions only");
        Prescription copy = new Prescription(newId, medicine, dosage, true, issuedBy);
        copy.issue(date);
        return copy;
    }

    public String getPrescriptionId() { return prescriptionId; }
    public String getMedicine() { return medicine; }
    public String getDosage() { return dosage; }
    public boolean isRepeat() { return repeat; }
    public Practitioner getIssuedBy() { return issuedBy; }
    public PrescriptionStatus getStatus() { return status; }
    public LocalDate getIssueDate() { return issueDate; }
}
