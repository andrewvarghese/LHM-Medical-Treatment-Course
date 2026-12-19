package lhm.notify;

/** Anything that can receive a notification. */
public interface Recipient {
    String getName();
    ContactDetails getContactDetails();
}
