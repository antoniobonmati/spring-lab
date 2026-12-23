package springlab.thesamemessagetwice;

import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** A queue in a table. A message stays in it until somebody says it is done. */
@Component
public class Mailbox {

    private final JdbcClient sql;

    Mailbox(JdbcClient sql) {
        this.sql = sql;
    }

    public Optional<Message> next() {
        return sql.sql("select id, customer, points from message where not done order by id limit 1")
                .query(Message.class)
                .optional();
    }

    public void done(Message message) {
        sql.sql("update message set done = true where id = ?").param(message.id()).update();
    }
}
