package springlab.thesamemessagetwice;

import org.springframework.stereotype.Component;

@Component
public class Delivery {

    private final Mailbox mailbox;
    private final Points points;

    Delivery(Mailbox mailbox, Points points) {
        this.mailbox = mailbox;
        this.points = points;
    }

    public void deliverOne() {
        mailbox.next().ifPresent(message -> {
            points.add(message); // one transaction
            mailbox.done(message); // the queue only hears of it now
        });
    }
}
