package springlab.thousandsofrows;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class SequenceProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE) // 50 ids at a time by default
    private Long id;

    private String name;

    protected SequenceProduct() {}

    public SequenceProduct(String name) {
        this.name = name;
    }

    public Long getId() {
        return id;
    }
}
