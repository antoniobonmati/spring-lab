package springlab.findwhatisslowfirst;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Customer {

    @Id
    private int id;

    private String name;

    public String getName() {
        return name;
    }
}
