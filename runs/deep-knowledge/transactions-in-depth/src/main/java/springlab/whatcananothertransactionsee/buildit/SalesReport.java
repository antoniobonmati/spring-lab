package springlab.whatcananothertransactionsee.buildit;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SalesReport {

    private final JdbcClient jdbc;
    private final Till till;

    SalesReport(JdbcClient jdbc, Till till) {
        this.jdbc = jdbc;
        this.till = till;
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ, readOnly = true)
    public String totalTwice() {
        int first = total();
        till.sell(5); // somebody sells while the report runs
        return "total " + first + ", then " + total();
    }

    public int total() {
        return jdbc.sql("select sum(amount) from sale").query(Integer.class).single();
    }
}
