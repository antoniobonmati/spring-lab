package springlab.whatcananothertransactionsee;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RepeatableRead implements PriceReading {

    private final JdbcClient jdbc;

    RepeatableRead(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public Reads twice(Runnable beforeFirstRead, Runnable betweenReads) {
        beforeFirstRead.run();
        int first = price();
        betweenReads.run();
        return new Reads(first, price());
    }

    private int price() {
        return jdbc.sql("select price from product where id = 1").query(Integer.class).single();
    }
}
