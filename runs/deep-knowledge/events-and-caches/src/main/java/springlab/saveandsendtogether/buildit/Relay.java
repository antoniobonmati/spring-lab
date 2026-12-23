package springlab.saveandsendtogether.buildit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class Relay {

    private static final Logger log = LoggerFactory.getLogger(Relay.class);

    record Waiting(int id, String item) {}

    private final JdbcClient sql;

    Relay(JdbcClient sql) {
        this.sql = sql;
    }

    @Scheduled(initialDelay = 1000, fixedDelay = 1000)
    public void sendWaiting() {
        var waiting = sql.sql("select id, item from outbox where not sent order by id")
                .query(Waiting.class)
                .list();
        for (var message : waiting) {
            log.info("sent: {}", message.item()); // your queue goes here
            sql.sql("update outbox set sent = true where id = ?").param(message.id()).update();
        }
    }
}
