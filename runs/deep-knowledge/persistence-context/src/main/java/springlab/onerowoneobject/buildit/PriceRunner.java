package springlab.onerowoneobject.buildit;

import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
public class PriceRunner implements CommandLineRunner {

    private final JdbcClient jdbc;
    private final PriceCheck prices;

    PriceRunner(JdbcClient jdbc, PriceCheck prices) {
        this.jdbc = jdbc;
        this.prices = prices;
    }

    @Override
    public void run(String... args) {
        jdbc.sql("insert into product (id, name, price) values (1, 'Mug', 10)").update();
        LoggerFactory.getLogger(PriceRunner.class).info(prices.check(1));
    }
}
