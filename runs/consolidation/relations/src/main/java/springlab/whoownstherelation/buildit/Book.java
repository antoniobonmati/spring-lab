package springlab.whoownstherelation.buildit;

import jakarta.persistence.CascadeType;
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

    @OneToMany(mappedBy = "book", cascade = CascadeType.ALL)
    private List<Review> reviews = new ArrayList<>();

    List<Review> getReviews() {
        return reviews;
    }

    void addReview(String text) {
        reviews.add(new Review(this, text));
    }
}
