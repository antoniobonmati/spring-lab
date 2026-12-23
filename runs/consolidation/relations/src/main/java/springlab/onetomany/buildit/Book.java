package springlab.onetomany.buildit;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Book {

    @Id
    private Long id;

    private String title;

    @OneToMany(mappedBy = "book")
    private List<Review> reviews = new ArrayList<>();

    String getTitle() {
        return title;
    }

    List<Review> getReviews() {
        return reviews;
    }
}
