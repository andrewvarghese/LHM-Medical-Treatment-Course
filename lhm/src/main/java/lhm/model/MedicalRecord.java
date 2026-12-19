package lhm.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import lhm.ocl.Ocl;

/** The history and allergies of one client. */
public class MedicalRecord {

    public record HistoryEntry(LocalDate date, String description) { }

    private final String recordId;
    private final Set<String> allergies = new TreeSet<>();
    private final List<HistoryEntry> history = new ArrayList<>();
    private LocalDate lastUpdated;

    private final Client owner;

    MedicalRecord(String recordId, Client owner) {
        this.recordId = recordId;
        this.owner = owner;
    }

    /** Records an allergy and cancels every prescription that now conflicts with it. */
    public List<Prescription> addAllergy(String allergy) {
        if (allergy == null || allergy.isBlank()) {
            throw new IllegalArgumentException("an allergy cannot be blank");
        }
        allergies.add(key(allergy));
        List<Prescription> cancelled = conflictingPrescriptions();
        cancelled.forEach(Prescription::cancel);
        Ocl.post("OCL-11", hasAllergy(allergy) && conflictingPrescriptions().isEmpty(),
                "no prescription still in use may contain an allergen");
        return cancelled;
    }

    private List<Prescription> conflictingPrescriptions() {
        return owner.viewTreatments().stream()
                .flatMap(course -> course.getPrescriptions().stream())
                .filter(p -> p.getStatus() != PrescriptionStatus.CANCELLED && hasAllergy(p.getMedicine()))
                .toList();
    }

    private static String key(String name) {
        return name.strip().toLowerCase(Locale.ROOT);
    }

    public boolean hasAllergy(String medicine) {
        return medicine != null && allergies.contains(key(medicine));
    }

    public void addEntry(LocalDate date, String description) {
        if (!(date != null && description != null && !description.isBlank())) {
            throw new IllegalStateException("a history entry needs a date and a description");
        }
        int before = history.size();
        history.add(new HistoryEntry(date, description));
        lastUpdated = date;
    }

    public List<HistoryEntry> getHistory() { return Collections.unmodifiableList(history); }

    public List<HistoryEntry> getHistory(LocalDate from, LocalDate to) {
        return history.stream()
                .filter(e -> !e.date().isBefore(from) && !e.date().isAfter(to))
                .toList();
    }

    public Set<String> getAllergies() { return Collections.unmodifiableSet(allergies); }
    public String getRecordId() { return recordId; }
    public LocalDate getLastUpdated() { return lastUpdated; }

    public String getSummary() {
        String known = allergies.isEmpty() ? "none" : String.join(", ", allergies);
        return "Allergies: " + known + " | History entries: " + history.size();
    }
}
