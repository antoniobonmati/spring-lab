package springlab.thecallthatskipsthetransaction.self;

import org.springframework.context.annotation.Lazy;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final JdbcClient jdbc;
    private final OrderService self;

    OrderService(JdbcClient jdbc, @Lazy OrderService self) {
        this.jdbc = jdbc;
        this.self = self;
    }

    @Transactional
    public void place(String item) {
        jdbc.sql("insert into orders (item) values (?)").param(item).update();
        self.audit(item);
        throw new IllegalStateException("payment refused");
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void audit(String item) {
        jdbc.sql("insert into audit (line) values (?)").param("tried " + item).update();
    }
}
