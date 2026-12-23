package springlab.thesamemessagetwice;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InsertFirst implements Points {

    private final JdbcClient sql;

    InsertFirst(JdbcClient sql) {
        this.sql = sql;
    }

    @Transactional
    @Override
    public void add(Message message) {
        int inserted = sql.sql("insert into handled (id) values (?) on conflict do nothing")
                .param(message.id())
                .update();
        if (inserted == 0) {
            return; // handled before
        }
        sql.sql("update account set points = points + ? where customer = ?")
                .params(message.points(), message.customer())
                .update();
    }
}
