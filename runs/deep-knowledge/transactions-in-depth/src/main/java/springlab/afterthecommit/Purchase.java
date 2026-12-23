package springlab.afterthecommit;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

@Entity
public class Purchase {

    @Id
    @GeneratedValue // a sequence: the id comes first, the insert waits for a flush
    private Long id;

    private String item;

    protected Purchase() {}

    public Purchase(String item) {
        this.item = item;
    }
}
