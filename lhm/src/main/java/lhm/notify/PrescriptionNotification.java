package lhm.notify;

/** Refined Abstraction for messages about a prescription. */
public class PrescriptionNotification extends Notification {

    private final String prescriptionId;

    public PrescriptionNotification(Recipient recipient, MessageSender sender, String prescriptionId) {
        super(recipient, sender);
        this.prescriptionId = prescriptionId;
    }

    @Override
    protected String buildMessage(String event) {
        return "Dear " + getRecipient().getName() + ", [Prescription " + prescriptionId + "] " + event;
    }
}
