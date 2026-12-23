package springlab.onebeanmanythreads;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SynchronizedSeats implements Seats {

    private final JdbcClient jdbc;

    SynchronizedSeats(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public synchronized boolean book(String who) { // one thread at a time, in this object
        int free = jdbc.sql("select free from concert where id = 1").query(Integer.class).single();
        if (free == 0) {
            return false;
        }
        jdbc.sql("update concert set free = ? where id = 1").param(free - 1).update();
        jdbc.sql("insert into ticket (owner) values (?)").param(who).update();
        return true;
    } // the lock is released here; the commit comes after
}
