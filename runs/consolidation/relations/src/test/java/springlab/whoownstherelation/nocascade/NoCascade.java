package springlab.whoownstherelation.nocascade;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;

/** The same two tables, mapped without a cascade, and with orphan removal. */
@SpringBootConfiguration
@EnableAutoConfiguration
public class NoCascade {

    @Entity(name = "PlainOrder")
    @Table(name = "orders")
    public static class Order {

        @Id
        Long id;

        @OneToMany(mappedBy = "order")
        public List<Line> lines = new ArrayList<>();
    }

    @Entity(name = "PlainLine")
    @Table(name = "order_line")
    public static class Line {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        Long id;

        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "order_id")
        Order order;

        public String product = "Grinder";
    }

    @Entity(name = "OwningOrder")
    @Table(name = "orders")
    public static class OwningOrder {

        @Id
        Long id;

        @OneToMany(mappedBy = "order", orphanRemoval = true)
        public List<OwnedLine> lines = new ArrayList<>();
    }

    @Entity(name = "OwnedLine")
    @Table(name = "order_line")
    public static class OwnedLine {

        @Id
        Long id;

        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "order_id")
        OwningOrder order;
    }
}
