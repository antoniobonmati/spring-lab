package springlab.allofitornoneofit;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
public class NoTransaction implements Transfers {

    private final JdbcClient database;

    NoTransaction(JdbcClient database) {
        this.database = database;
    }

    @Override
    public void send(String from, String to, int amount) {
        database.sql("update account "
                        + "set balance = balance - ? "
                        + "where owner = ?")
                .params(amount, from)
                .update();
        int credited = database
                .sql("update account "
                        + "set balance = balance + ? "
                        + "where owner = ? and open")
                .params(amount, to)
                .update();
        if (credited == 0) {
            throw new IllegalStateException(
                    "The account of " + to + " is closed");
        }
    }
}
