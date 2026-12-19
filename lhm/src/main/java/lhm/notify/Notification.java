package lhm.notify;

/** Bridge Abstraction: what is said, independent of how it is sent. */
public abstract class Notification {

    private final Recipient recipient;
    private final MessageSender sender;

    protected Notification(Recipient recipient, MessageSender sender) {
        this.recipient = recipient;
        this.sender = sender;
    }

    protected Recipient getRecipient() { return recipient; }

    protected abstract String buildMessage(String event);

    /** Template method: build the text, choose the address, deliver. */
    public boolean send(String message) {
        String text = buildMessage(message);
        String address = sender.selectAddress(recipient.getContactDetails());
        return sender.deliver(address, text);
    }
}
