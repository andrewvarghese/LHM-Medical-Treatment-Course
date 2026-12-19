package lhm.model;

import java.time.LocalDate;

/** A report or document attached to a course. */
public class ClinicalReport {

    private final String reportId;
    private final String title;
    private final LocalDate createdDate;
    private String documentRef;

    public ClinicalReport(String reportId, String title, LocalDate createdDate) {
        this.reportId = reportId;
        this.title = title;
        this.createdDate = createdDate;
    }

    public void attachDocument(String reference) {
        if (reference == null || reference.isBlank()) {
            throw new IllegalArgumentException("a document reference is required");
        }
        documentRef = reference;
    }

    public String getReportId() { return reportId; }
    public String getTitle() { return title; }
    public LocalDate getCreatedDate() { return createdDate; }
    public String getDocumentRef() { return documentRef; }
}
