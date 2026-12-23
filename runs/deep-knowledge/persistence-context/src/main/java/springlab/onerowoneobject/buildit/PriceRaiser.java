package springlab.onerowoneobject.buildit;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Somebody else: a transaction of its own, committed before it returns. */
@Service
public class PriceRaiser {

    private final JdbcClient jdbc;

    PriceRaiser(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void raise(long id) {
        jdbc.sql("update product set price = price + 2 where id = ?").param(id).update();
    }
}
