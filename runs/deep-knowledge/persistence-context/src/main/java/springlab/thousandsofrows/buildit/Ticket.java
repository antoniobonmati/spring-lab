package springlab.thousandsofrows.buildit;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

@Entity
public class Ticket {

    @Id
    private Long number;

    // Null until the row exists, so Spring Data knows the ticket is new without looking.
    @Version
    private Long version;

    protected Ticket() {}

    public Ticket(long number) {
        this.number = number;
    }
}
