package lhm.data;

import java.time.LocalDate;
import lhm.model.Client;
import lhm.model.Consultant;
import lhm.model.InsurancePolicy;
import lhm.model.Practitioner;
import lhm.model.Surgeon;
import lhm.model.TreatmentManagementSystem;

/** Fictitious data for the demonstration and the tests. */
public final class SeedData {

    private SeedData() { }

    public static void load(TreatmentManagementSystem tms) {
        tms.addPractitioner(new Practitioner("P001", "Dr Amelia Hart", LocalDate.of(1980, 3, 14),
                "07700 900101", "amelia.hart@lhm.example", "General practice"));
        tms.addPractitioner(new Surgeon("P002", "Mr Ravi Menon", LocalDate.of(1975, 7, 2),
                "07700 900102", "ravi.menon@lhm.example", "Surgery", "Orthopaedic"));
        tms.addPractitioner(new Consultant("P003", "Dr Sofia Rossi", LocalDate.of(1983, 11, 21),
                "07700 900103", "sofia.rossi@lhm.example", "Cardiology", "Heart Unit"));

        Client olivia = new Client("C001", "Olivia Brown", LocalDate.of(1990, 5, 9),
                "07700 900201", "olivia.brown@example.test", "12 Elm Road, London");
        olivia.getMedicalRecord().addAllergy("Penicillin");
        olivia.getMedicalRecord().addEntry(LocalDate.of(2024, 2, 10), "Knee sprain, physiotherapy");
        olivia.getMedicalRecord().addEntry(LocalDate.of(2025, 9, 3), "Knee pain, scan ordered");
        new InsurancePolicy("POL-100", "Thames Mutual", 2000.00, 0.10, olivia);
        tms.addClient(olivia);

        Client daniel = new Client("C002", "Daniel Okafor", LocalDate.of(1985, 1, 30),
                "07700 900202", "daniel.okafor@example.test", "4 Station Lane, London");
        daniel.getMedicalRecord().addAllergy("Aspirin");
        daniel.getMedicalRecord().addEntry(LocalDate.of(2025, 4, 18), "Annual check-up");
        tms.addClient(daniel);

        Client priya = new Client("C003", "Priya Nair", LocalDate.of(1998, 8, 12),
                "07700 900203", "priya.nair@example.test", "77 Mill Street, London");
        priya.getMedicalRecord().addAllergy("Ibuprofen");
        tms.addClient(priya);

        Client george = new Client("C004", "George Wright", LocalDate.of(1959, 12, 5),
                "07700 900204", "george.wright@example.test", "3 Park View, London");
        new InsurancePolicy("POL-200", "Harbour Health", 500.00, 0.05, george);
        tms.addClient(george);
    }
}
