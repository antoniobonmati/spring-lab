package springlab.atransactioninsideanother;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RequiresNewPoints implements Points {

    private final JdbcClient jdbc;

    RequiresNewPoints(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void add(String item) {
        jdbc.sql("insert into points (reason) values (?)").param(item).update();
        throw new IllegalStateException("points are down");
    }
}
