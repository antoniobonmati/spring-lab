package springlab.thousandsofrows;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class IdentityProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // the column numbers itself
    private Long id;

    private String name;

    protected IdentityProduct() {}

    public IdentityProduct(String name) {
        this.name = name;
    }
}
