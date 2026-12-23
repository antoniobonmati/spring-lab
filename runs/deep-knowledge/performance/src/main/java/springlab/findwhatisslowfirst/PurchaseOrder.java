package springlab.findwhatisslowfirst;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
public class PurchaseOrder {

    @Id
    private int id;

    private String item;

    @ManyToOne(fetch = FetchType.LAZY)
    private Customer customer;

    public int getId() {
        return id;
    }

    public String getItem() {
        return item;
    }

    public String getCustomerName() {
        return customer.getName(); // loads the customer the first time
    }
}
