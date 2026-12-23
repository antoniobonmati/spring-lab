package springlab.thecallthatskipsthetransaction.self;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
public class OrderRunner implements CommandLineRunner {

    private final OrderService orders;
    private final JdbcClient jdbc;

    OrderRunner(OrderService orders, JdbcClient jdbc) {
        this.orders = orders;
        this.jdbc = jdbc;
    }

    @Override
    public void run(String... args) {
        try {
            orders.place("coffee");
        } catch (IllegalStateException refused) {
            System.out.println("order failed: " + refused.getMessage());
        }
        System.out.println("audit lines: "
                + jdbc.sql("select count(*) from audit").query(Integer.class).single());
    }
}
