package springlab.loadonlywhatyoushow.lazybody;

import jakarta.persistence.Basic;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;

@Entity
public class Article {

    @Id
    private Long id;

    private String title;

    @Basic(fetch = FetchType.LAZY)
    private String body;

    String getTitle() {
        return title;
    }
}
