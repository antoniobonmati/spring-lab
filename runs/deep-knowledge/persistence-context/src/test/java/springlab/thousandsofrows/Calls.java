package springlab.thousandsofrows;

import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.Session;
import springlab.testing.JdbcWatch;

/**
 * The calls made to the database, with the rows each carried, and the most entities the
 * persistence context held at the moment of one.
 */
class Calls {

    record Call(String sql, int rows) {}

    static final List<Call> MADE = new ArrayList<>();
    static int mostHeld;
    static EntityManager entities;

    static void clear() {
        MADE.clear();
        mostHeld = 0;
    }

    static JdbcWatch watch() {
        return new JdbcWatch(call -> {
            if (!call.kind().equals("execute") && !call.kind().equals("batch")) return;
            MADE.add(new Call(call.sql(), call.rows()));
            if (entities != null) {
                mostHeld = Math.max(mostHeld, entities.unwrap(Session.class).getStatistics().getEntityCount());
            }
        });
    }
}
