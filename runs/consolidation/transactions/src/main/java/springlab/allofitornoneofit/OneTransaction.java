package springlab.allofitornoneofit;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The same two updates, now in one transaction. */
@Service
public class OneTransaction extends NoTransaction {

    OneTransaction(JdbcClient database) {
        super(database);
    }

    @Override
    @Transactional
    public void send(String from, String to, int amount) {
        super.send(from, to, amount);
    }
}
