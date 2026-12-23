package springlab.remembertheanswer;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
public class Prices {

    private final JdbcClient sql;

    Prices(JdbcClient sql) {
        this.sql = sql;
    }

    @Cacheable("prices")
    public int price(String item) {
        return sql.sql("select amount from price where item = ?")
                .param(item)
                .query(Integer.class)
                .single();
    }

    @CacheEvict(cacheNames = "prices", key = "#item")
    public void change(String item, int amount) {
        sql.sql("update price set amount = ? where item = ?").params(amount, item).update();
    }
}
