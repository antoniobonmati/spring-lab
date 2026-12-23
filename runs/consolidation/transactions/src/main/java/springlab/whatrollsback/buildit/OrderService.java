package springlab.whatrollsback.buildit;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final JdbcClient database;

    OrderService(JdbcClient database) {
        this.database = database;
    }

    @Transactional
    public void order(String product) {
        database.sql("insert into orders (product) values (?)")
                .param(product)
                .update();
        int taken = database
                .sql("update stock set units = units - 1 "
                        + "where product = ? and units > 0")
                .param(product)
                .update();
        if (taken == 0) {
            throw new OutOfStockException();
        }
    }
}
