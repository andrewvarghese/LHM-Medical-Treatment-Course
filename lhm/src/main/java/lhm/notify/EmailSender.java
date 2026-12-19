package lhm.notify;

import java.io.PrintStream;

/** Concrete Implementor A: simulated email delivery. */
public class EmailSender implements MessageSender {

    private final String smtpServer;
    private final PrintStream out;

    public EmailSender(String smtpServer, PrintStream out) {
        this.smtpServer = smtpServer;
        this.out = out;
    }

    @Override
    public String channel() { return "EMAIL"; }

    @Override
    public String selectAddress(ContactDetails contact) { return contact.email(); }

    @Override
    public boolean deliver(String address, String text) {
        if (address == null || address.isBlank()) {
            return false;
        }
        out.println("[EMAIL via " + smtpServer + "] to " + address + ": " + text);
        return true;
    }
}
