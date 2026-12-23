package springlab.thousandsofrows.buildit;

import java.util.stream.LongStream;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class TicketImport implements CommandLineRunner {

    private final TicketRepository tickets;

    TicketImport(TicketRepository tickets) {
        this.tickets = tickets;
    }

    @Override
    public void run(String... args) {
        // saveAll is one transaction.
        tickets.saveAll(LongStream.rangeClosed(1, 1_000).mapToObj(Ticket::new).toList());
    }
}
