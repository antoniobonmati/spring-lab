package springlab.thesamemessagetwice;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SaveFirst implements Points {

    private final HandledRepository handled;
    private final JdbcClient sql;

    SaveFirst(HandledRepository handled, JdbcClient sql) {
        this.handled = handled;
        this.sql = sql;
    }

    @Transactional
    @Override
    public void add(Message message) {
        // The id is the primary key, so a second time has to fail here. Or has it?
        handled.save(new Handled(message.id()));
        sql.sql("update account set points = points + ? where customer = ?")
                .params(message.points(), message.customer())
                .update();
    }
}
