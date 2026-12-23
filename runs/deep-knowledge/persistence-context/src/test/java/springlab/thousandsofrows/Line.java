package springlab.thousandsofrows;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** A second table, to save rows of two kinds one after the other. */
@Entity
public class Line {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    private Long id;

    private Long productId;

    protected Line() {}

    Line(Long productId) {
        this.productId = productId;
    }
}
