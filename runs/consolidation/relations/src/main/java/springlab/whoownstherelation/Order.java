package springlab.whoownstherelation;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    private Long id;

    private String customer;

    @OneToMany(
            mappedBy = "order",
            cascade = CascadeType.ALL)
    private List<OrderLine> lines = new ArrayList<>();

    public List<OrderLine> getLines() {
        return lines;
    }

    /** Sets both sides of the relation. */
    public void addLine(OrderLine line) {
        lines.add(line);
        line.setOrder(this);
    }
}
