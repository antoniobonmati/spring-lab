package springlab.howmanyconnections;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Product {

    @Id
    private String item;

    private int price;
    private int stock;

    public int getPrice() {
        return price;
    }

    public int getStock() {
        return stock;
    }
}
