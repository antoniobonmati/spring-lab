package springlab.twopeopleeditthesamerow.buildit;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

@Entity
public class Book {

    @Id
    private Long id;

    private String title;

    @Version
    private Long version;

    protected Book() {}

    Book(Long id, String title, Long version) {
        this.id = id;
        this.title = title;
        this.version = version;
    }
}
