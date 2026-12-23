package springlab.whatrollsback;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RollsBackForChecked implements Shop {

    private final JdbcClient database;

    RollsBackForChecked(JdbcClient database) {
        this.database = database;
    }

    @Override
    @Transactional(rollbackFor = OutOfStockException.class)
    public void order(String product) throws OutOfStockException {
        database.sql("insert into orders (product) values (?)")
                .param(product)
                .update();
        throw new OutOfStockException(product);
    }
}
