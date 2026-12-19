package lhm.app;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import lhm.data.SeedData;
import lhm.model.AppointmentType;
import lhm.model.Consultation;
import lhm.model.Operation;
import lhm.model.Prescription;
import lhm.model.TreatmentCourse;
import lhm.model.TreatmentManagementSystem;
import lhm.model.Vaccination;
import lhm.notify.EmailSender;
import lhm.notify.SmsSender;

/** Console demonstration of the Manage Treatment Course use case. */
public final class Main {

    private Main() { }

    public static void main(String[] args) {
        Clock clock = Clock.fixed(Instant.parse("2026-11-02T09:00:00Z"), ZoneOffset.UTC);
        TreatmentManagementSystem tms = new TreatmentManagementSystem(clock,
                new EmailSender("smtp.lhm.example", System.out),
                new SmsSender("LHM-SMS-01", System.out));
        SeedData.load(tms);

        System.out.println("=== 1. Main flow: Olivia Brown ===");
        tms.requestAppointment("C001", AppointmentType.ONLINE);
        TreatmentCourse first = tms.createTreatmentCourse("C001", "P001");
        String id = first.getCourseId();
        System.out.println(tms.getMedicalRecord("C001").getSummary());
        tms.addTreatmentItem(id, new Operation("I-1", "Knee arthroscopy", 1800, true));
        tms.addTreatmentItem(id, new Consultation("I-2", "Orthopaedic review", 60, 45));
        tms.addTreatmentItem(id, new Vaccination("I-3", "Tetanus booster", 30, "Tetanus"));
        tms.assignPractitioner(id, "P002");
        tms.changeDuration(id, LocalDate.of(2026, 12, 15));
        System.out.printf("Estimate: %.2f%n", tms.estimateCost(id));
        tms.recordClientAgreement(id, true);
        System.out.println("Status: " + first.getStatus() + ", team size " + first.getTeam().size());
        attempt("Prescribe penicillin", () -> tms.issuePrescription(id, "Penicillin", "250mg", false));
        Prescription rx = tms.issuePrescription(id, "Ibuprofen", "400mg", false);
        tms.generateRepeat(rx.getPrescriptionId());
        tms.suspendPrescription(rx.getPrescriptionId());
        tms.completeTreatment(id, 2300.00, LocalDate.of(2026, 12, 10));
        System.out.println("Status: " + first.getStatus() + ", final cost " + first.getFinalCost());

        System.out.println("\n=== 2. Alternative flow A1: estimate rejected ===");
        tms.requestAppointment("C002", AppointmentType.WALK_IN);
        TreatmentCourse second = tms.createTreatmentCourse("C002", "P001");
        tms.addTreatmentItem(second.getCourseId(), new Consultation("I-4", "Back assessment", 60, 90));
        System.out.printf("Estimate: %.2f%n", tms.estimateCost(second.getCourseId()));
        tms.recordClientAgreement(second.getCourseId(), false);
        System.out.println("Status: " + second.getStatus());

        System.out.println("\n=== 3. Alternative flow A5: cancel and restart ===");
        tms.requestAppointment("C003", AppointmentType.ONLINE);
        TreatmentCourse third = tms.createTreatmentCourse("C003", "P001");
        tms.addTreatmentItem(third.getCourseId(), new Consultation("I-5", "Check-up", 45, 30));
        System.out.printf("Estimate: %.2f%n", tms.estimateCost(third.getCourseId()));
        tms.recordClientAgreement(third.getCourseId(), true);
        tms.cancelTreatment(third.getCourseId());
        System.out.printf("Restarted, new estimate: %.2f%n", tms.restartTreatment(third.getCourseId()));
        System.out.println("Status: " + third.getStatus());

        System.out.println("\n=== 4. Business rules enforced ===");
        attempt("Add item to active course", () -> tms.addTreatmentItem(third.getCourseId(),
                new Consultation("I-6", "Extra", 40, 30)));
        attempt("Negative final cost", () -> tms.completeTreatment(third.getCourseId(), -1,
                LocalDate.of(2026, 12, 1)));
        attempt("Course without appointment", () -> tms.createTreatmentCourse("C004", "P001"));

        System.out.println("\n=== 5. Site manager: treatment list ===");
        System.out.printf("%-8s %-15s %-10s %10s %10s%n", "Course", "Client", "Status", "Estimate", "Final");
        for (TreatmentCourse c : tms.getTreatmentList()) {
            System.out.printf("%-8s %-15s %-10s %10.2f %10s%n", c.getCourseId(), c.getClient().getName(),
                    c.getStatus(), c.getEstimatedCost(),
                    c.getFinalCost() == null ? "-" : String.format("%.2f", c.getFinalCost()));
        }
    }

    private static void attempt(String label, Runnable action) {
        try {
            action.run();
            System.out.println(label + ": allowed");
        } catch (RuntimeException e) {
            System.out.println(label + ": blocked by " + e.getMessage());
        }
    }
}
