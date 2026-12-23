package springlab.atransactioninsideanother;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Orders {

    private static final Logger log = LoggerFactory.getLogger(Orders.class);

    private final JdbcClient jdbc;
    private final Points points;

    Orders(JdbcClient jdbc, Points points) {
        this.jdbc = jdbc;
        this.points = points;
    }

    @Transactional
    public void place(String item) {
        jdbc.sql("insert into orders (item) values (?)").param(item).update();
        try {
            points.add(item);
        } catch (IllegalStateException failure) {
            // Points can wait: the order must not be lost for them.
            log.warn("no points this time: {}", failure.getMessage());
        }
    }
}
