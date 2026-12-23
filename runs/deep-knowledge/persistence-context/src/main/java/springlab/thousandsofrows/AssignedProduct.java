package springlab.thousandsofrows;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class AssignedProduct {

    @Id
    private Long id; // your code sets it

    private String name;

    protected AssignedProduct() {}

    public AssignedProduct(long id, String name) {
        this.id = id;
        this.name = name;
    }
}
