package lhm.notify;

/** Refined Abstraction for messages about a treatment course. */
public class TreatmentNotification extends Notification {

    private final String courseId;

    public TreatmentNotification(Recipient recipient, MessageSender sender, String courseId) {
        super(recipient, sender);
        this.courseId = courseId;
    }

    @Override
    protected String buildMessage(String event) {
        String subject = courseId == null ? "[LHM] " : "[Treatment course " + courseId + "] ";
        return "Dear " + getRecipient().getName() + ", " + subject + event;
    }
}
