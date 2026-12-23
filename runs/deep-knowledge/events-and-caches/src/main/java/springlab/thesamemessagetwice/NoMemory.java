package springlab.thesamemessagetwice;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NoMemory implements Points {

    private final JdbcClient sql;

    NoMemory(JdbcClient sql) {
        this.sql = sql;
    }

    @Transactional
    @Override
    public void add(Message message) {
        sql.sql("update account set points = points + ? where customer = ?")
                .params(message.points(), message.customer())
                .update();
    }
}
