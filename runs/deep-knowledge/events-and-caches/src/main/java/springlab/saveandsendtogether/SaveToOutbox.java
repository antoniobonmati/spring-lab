package springlab.saveandsendtogether;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SaveToOutbox implements Orders {

    private final JdbcClient sql;

    SaveToOutbox(JdbcClient sql) {
        this.sql = sql;
    }

    @Transactional // the order and the message to send: both, or neither
    @Override
    public void place(String item) {
        sql.sql("insert into orders (item) values (?)").param(item).update();
        sql.sql("insert into outbox (item) values (?)").param(item).update();
    }
}
