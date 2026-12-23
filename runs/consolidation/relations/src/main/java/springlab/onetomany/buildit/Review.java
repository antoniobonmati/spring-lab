package springlab.onetomany.buildit;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
public class Review {

    @Id
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private Book book;

    private String text;

    String getText() {
        return text;
    }
}
