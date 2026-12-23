package springlab.whowaitsforwhom;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Author {

    @Id
    private Integer id;

    private String name;

    private String email;

    public String getName() {
        return name;
    }
}
