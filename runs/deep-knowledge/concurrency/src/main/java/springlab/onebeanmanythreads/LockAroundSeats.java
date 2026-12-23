package springlab.onebeanmanythreads;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class LockAroundSeats implements Seats {

    private final JdbcClient jdbc;
    private final TransactionTemplate transaction;

    LockAroundSeats(JdbcClient jdbc, TransactionTemplate transaction) {
        this.jdbc = jdbc;
        this.transaction = transaction;
    }

    @Override
    public synchronized boolean book(String who) {
        // Begins and commits inside the lock.
        return transaction.execute(status -> {
            int free = jdbc.sql("select free from concert where id = 1").query(Integer.class).single();
            if (free == 0) {
                return false;
            }
            jdbc.sql("update concert set free = ? where id = 1").param(free - 1).update();
            jdbc.sql("insert into ticket (owner) values (?)").param(who).update();
            return true;
        });
    }
}
