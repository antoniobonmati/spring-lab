package springlab.saveandsendtogether;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Sends what the outbox holds, again and again. */
@Component
public class Relay {

    record Waiting(int id, String item) {}

    private final JdbcClient sql;
    private final Warehouse warehouse;

    Relay(JdbcClient sql, Warehouse warehouse) {
        this.sql = sql;
        this.warehouse = warehouse;
    }

    @Scheduled(initialDelayString = "${relay.delay:1s}", fixedDelayString = "${relay.delay:1s}")
    public void sendWaiting() {
        var waiting = sql.sql("select id, item from outbox where not sent order by id")
                .query(Waiting.class)
                .list();
        for (var message : waiting) {
            warehouse.send(message.item());
            sql.sql("update outbox set sent = true where id = ?").param(message.id()).update();
        }
    }
}
