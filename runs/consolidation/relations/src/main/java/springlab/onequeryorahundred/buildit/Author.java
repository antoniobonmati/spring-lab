package springlab.onequeryorahundred.buildit;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Author {

    @Id
    private Long id;

    private String name;

    String getName() {
        return name;
    }
}
