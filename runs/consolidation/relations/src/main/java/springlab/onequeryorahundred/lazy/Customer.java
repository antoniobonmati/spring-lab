package springlab.onequeryorahundred.lazy;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Customer {

    @Id
    private Long id;

    private String name;

    String getName() {
        return name;
    }
}
