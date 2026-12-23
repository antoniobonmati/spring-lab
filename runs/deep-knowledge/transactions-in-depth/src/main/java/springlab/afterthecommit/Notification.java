package springlab.afterthecommit;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

@Entity
public class Notification {

    @Id
    @GeneratedValue // a sequence: the id comes first, the insert waits for a flush
    private Long id;

    private String text;

    protected Notification() {}

    public Notification(String text) {
        this.text = text;
    }
}
