package lhm.notify;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class NotificationBridgeTest {

    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    private final PrintStream out = new PrintStream(buffer);

    private static Recipient recipient(String email, String phone) {
        return new Recipient() {
            public String getName() { return "Sam"; }
            public ContactDetails getContactDetails() { return new ContactDetails(email, phone); }
        };
    }

    @Test @DisplayName("NB-01 the same notification works over email and SMS")
    void channels() {
        Recipient sam = recipient("sam@example.test", "07700 900000");
        assertTrue(new TreatmentNotification(sam, new EmailSender("s", out), "TC-1").send("Hi"));
        assertTrue(new TreatmentNotification(sam, new SmsSender("g", out), "TC-1").send("Hi"));
        assertTrue(buffer.toString().contains("[EMAIL via s] to sam@example.test"));
        assertTrue(buffer.toString().contains("[SMS via g] to 07700 900000"));
    }

    @Test @DisplayName("NB-02 each notification type words the message differently")
    void wording() {
        RecordingSender r = new RecordingSender("EMAIL");
        Recipient sam = recipient("e", "p");
        new TreatmentNotification(sam, r, null).send("Hi");
        new PrescriptionNotification(sam, r, "RX-1").send("Hi");
        assertEquals("e | Dear Sam, [LHM] Hi", r.sent().get(0));
        assertEquals("e | Dear Sam, [Prescription RX-1] Hi", r.sent().get(1));
    }

    @Test @DisplayName("NB-03 a missing address is reported as not delivered")
    void missing() {
        Recipient sam = recipient("", "");
        assertFalse(new TreatmentNotification(sam, new EmailSender("s", out), null).send("Hi"));
        assertFalse(new TreatmentNotification(sam, new SmsSender("g", out), null).send("Hi"));
        assertEquals("", buffer.toString());
    }
}
