package springlab.whowaitsforwhom;

import java.util.concurrent.CompletableFuture;
import org.springframework.jdbc.core.simple.JdbcClient;
import springlab.testing.Database;

/** Looks at the two transactions from a third connection, with PostgreSQL's own views. */
final class Watching {

    private final JdbcClient jdbc;

    Watching(Database database) {
        jdbc = database.sql();
    }

    /** The lock on the author's row, as the extension pgrowlocks names it. */
    String rowLock() {
        jdbc.sql("create extension if not exists pgrowlocks").update();
        return jdbc.sql("select array_to_string(modes, ', ') from pgrowlocks('author')")
                .query(String.class)
                .single();
    }

    /** The last statement of the transaction that is open and doing nothing. */
    String holderStatement() {
        return jdbc.sql("select query from pg_stat_activity "
                        + "where datname = current_database() and state = 'idle in transaction'")
                .query(String.class)
                .single();
    }

    /**
     * Waits until the other one has either finished or is waiting for a lock. Gives the lock it
     * waits for, or "" when it finished. No sleeps: one of the two must happen.
     */
    String waitsFor(CompletableFuture<?> other) {
        while (true) {
            var waiting = jdbc.sql("select l.mode || ' on ' || l.locktype from pg_locks l "
                            + "join pg_stat_activity a on a.pid = l.pid "
                            + "where a.datname = current_database() and not l.granted")
                    .query(String.class)
                    .optional();
            if (waiting.isPresent()) return waiting.get();
            if (other.isDone()) {
                other.join(); // fails here if it failed
                return "";
            }
            Thread.onSpinWait();
        }
    }
}
