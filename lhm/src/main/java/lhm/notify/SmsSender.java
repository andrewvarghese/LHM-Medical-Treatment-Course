package lhm.notify;

import java.io.PrintStream;

/** Concrete Implementor B: simulated SMS delivery. */
public class SmsSender implements MessageSender {

    private final String gatewayId;
    private final PrintStream out;

    public SmsSender(String gatewayId, PrintStream out) {
        this.gatewayId = gatewayId;
        this.out = out;
    }

    @Override
    public String channel() { return "SMS"; }

    @Override
    public String selectAddress(ContactDetails contact) { return contact.phone(); }

    @Override
    public boolean deliver(String address, String text) {
        if (address == null || address.isBlank()) {
            return false;
        }
        out.println("[SMS via " + gatewayId + "] to " + address + ": " + text);
        return true;
    }
}
