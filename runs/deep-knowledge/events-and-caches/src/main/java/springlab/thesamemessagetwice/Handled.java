package springlab.thesamemessagetwice;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** The id of a message already handled. The id is the primary key. */
@Entity
public class Handled {

    @Id
    private String id;

    protected Handled() {}

    public Handled(String id) {
        this.id = id;
    }
}
