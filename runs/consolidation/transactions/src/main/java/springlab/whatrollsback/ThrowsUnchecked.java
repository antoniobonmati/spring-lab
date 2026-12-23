package springlab.whatrollsback;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ThrowsUnchecked implements Shop {

    private final JdbcClient database;

    ThrowsUnchecked(JdbcClient database) {
        this.database = database;
    }

    @Override
    @Transactional
    public void order(String product) {
        database.sql("insert into orders (product) values (?)")
                .param(product)
                .update();
        throw new IllegalStateException(
                "No " + product + " left");
    }
}
