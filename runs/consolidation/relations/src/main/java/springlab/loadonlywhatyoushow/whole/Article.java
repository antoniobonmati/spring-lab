package springlab.loadonlywhatyoushow.whole;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Article {

    @Id
    private Long id;

    private String title;

    private String body;

    String getTitle() {
        return title;
    }
}
