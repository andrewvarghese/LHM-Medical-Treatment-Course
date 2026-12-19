package lhm.notify;

/** Bridge Implementor: how a message is delivered. */
public interface MessageSender {
    String channel();
    String selectAddress(ContactDetails contact);
    boolean deliver(String address, String text);
}
