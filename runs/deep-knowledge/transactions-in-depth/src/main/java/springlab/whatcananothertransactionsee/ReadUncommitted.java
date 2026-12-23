package springlab.whatcananothertransactionsee;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReadUncommitted implements PriceReading {

    private final JdbcClient jdbc;

    ReadUncommitted(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(isolation = Isolation.READ_UNCOMMITTED)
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
