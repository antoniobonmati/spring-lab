package springlab.saveandsendtogether.buildit;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class Shop implements ApplicationRunner {

    private final JdbcClient sql;
    private final TransactionTemplate transaction;

    Shop(JdbcClient sql, TransactionTemplate transaction) {
        this.sql = sql;
        this.transaction = transaction;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (args.containsOption("order")) {
            transaction.executeWithoutResult(status -> {
                sql.sql("insert into orders (item) values ('coffee')").update();
                sql.sql("insert into outbox (item) values ('coffee')").update();
            });
            Runtime.getRuntime().halt(1); // the crash, right after the commit
        }
    }
}
