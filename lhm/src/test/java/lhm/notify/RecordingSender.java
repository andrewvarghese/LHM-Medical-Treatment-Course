package lhm.notify;

import java.util.ArrayList;
import java.util.List;

/** Test double: records messages instead of sending them. */
public class RecordingSender implements MessageSender {

    private final String channel;
    private final List<String> sent = new ArrayList<>();

    public RecordingSender(String channel) {
        this.channel = channel;
    }

    @Override
    public String channel() { return channel; }

    @Override
    public String selectAddress(ContactDetails contact) {
        return channel.equals("SMS") ? contact.phone() : contact.email();
    }

    @Override
    public boolean deliver(String address, String text) {
        sent.add(address + " | " + text);
        return true;
    }

    public List<String> sent() { return sent; }
    public String last() { return sent.get(sent.size() - 1); }
}
