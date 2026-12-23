package springlab.twopeopleeditthesamerow.unversioned;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Product {

    @Id
    private Long id;

    private String name;

    private int price;

    String getName() {
        return name;
    }

    int getPrice() {
        return price;
    }

    void change(String name, int price) {
        this.name = name;
        this.price = price;
    }
}
