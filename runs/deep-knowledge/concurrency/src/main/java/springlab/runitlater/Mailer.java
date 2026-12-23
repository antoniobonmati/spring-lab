package springlab.runitlater;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class Mailer {

    private final MailServer server;

    Mailer(MailServer server) {
        this.server = server;
    }

    @Async // the caller goes on; a thread of the pool does this later
    public void confirm(int order) {
        server.deliver(order);
    }
}
