package springlab.onebeanmanythreads;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GuardedSeats implements Seats {

    private final JdbcClient jdbc;

    GuardedSeats(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public boolean book(String who) {
        // Takes a seat only if one is free: checking and taking are one statement.
        int taken = jdbc.sql("update concert set free = free - 1 "
                        + "where id = 1 and free > 0")
                .update();
        if (taken == 0) {
            return false;
        }
        jdbc.sql("insert into ticket (owner) values (?)").param(who).update();
        return true;
    }
}
