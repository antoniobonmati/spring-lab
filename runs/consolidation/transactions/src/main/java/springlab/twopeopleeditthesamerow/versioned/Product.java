package springlab.twopeopleeditthesamerow.versioned;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

@Entity
public class Product {

    @Id
    private Long id;

    private String name;

    private int price;

    @Version
    private Long version;

    protected Product() {}

    Product(Long id, String name, int price, Long version) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.version = version;
    }

    String getName() {
        return name;
    }

    int getPrice() {
        return price;
    }

    Long getVersion() {
        return version;
    }

    void change(String name, int price) {
        this.name = name;
        this.price = price;
    }
}
