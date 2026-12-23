package springlab.saveandsendtogether;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
public class SendAfterCommit implements Orders {

    public record OrderPlaced(String item) {}

    private final JdbcClient sql;
    private final ApplicationEventPublisher events;
    private final Warehouse warehouse;

    SendAfterCommit(JdbcClient sql, ApplicationEventPublisher events, Warehouse warehouse) {
        this.sql = sql;
        this.events = events;
        this.warehouse = warehouse;
    }

    @Transactional
    @Override
    public void place(String item) {
        sql.sql("insert into orders (item) values (?)").param(item).update();
        events.publishEvent(new OrderPlaced(item));
    }

    @TransactionalEventListener // after the commit: the order is safe by now
    public void send(OrderPlaced placed) {
        warehouse.send(placed.item());
    }
}
