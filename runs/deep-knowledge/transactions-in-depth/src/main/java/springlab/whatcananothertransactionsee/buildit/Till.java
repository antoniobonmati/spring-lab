package springlab.whatcananothertransactionsee.buildit;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Till {

    private final JdbcClient jdbc;

    Till(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // A transaction of its own: committed when the method returns.
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void sell(int amount) {
        jdbc.sql("insert into sale (amount) values (?)").param(amount).update();
    }
}
