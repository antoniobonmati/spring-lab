package springlab.afterthecommit;

import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class JdbcListener {

    private final JdbcClient jdbc;

    JdbcListener(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @TransactionalEventListener
    public void on(OrderPlaced placed) {
        jdbc.sql("insert into notification (id, text) values (nextval('notification_seq'), ?)")
                .param(placed.item() + " is on its way")
                .update();
        LoggerFactory.getLogger(JdbcListener.class).info("update() returned");
    }
}
