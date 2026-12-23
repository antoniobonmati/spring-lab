package springlab.letthedatabasesayno;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The same check and insert, now in one transaction. */
@Service
public class InOneTransaction extends CheckThenSave {

    InOneTransaction(JdbcClient database) {
        super(database);
    }

    @Override
    @Transactional
    public boolean register(String email) {
        return super.register(email);
    }
}
