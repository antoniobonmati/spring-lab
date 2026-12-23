package springlab.atransactioninsideanother;

import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
public class OrderRunner implements CommandLineRunner {

    private final Orders orders;
    private final JdbcClient jdbc;

    OrderRunner(Orders orders, JdbcClient jdbc) {
        this.orders = orders;
        this.jdbc = jdbc;
    }

    @Override
    public void run(String... args) {
        orders.place("coffee");
        LoggerFactory.getLogger(OrderRunner.class).info("orders {}, points {}", count("orders"), count("points"));
    }

    private int count(String table) {
        return jdbc.sql("select count(*) from " + table).query(Integer.class).single();
    }
}
