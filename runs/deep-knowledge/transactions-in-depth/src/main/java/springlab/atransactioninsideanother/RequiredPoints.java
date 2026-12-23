package springlab.atransactioninsideanother;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RequiredPoints implements Points {

    private final JdbcClient jdbc;

    RequiredPoints(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional // propagation = REQUIRED, the default
    public void add(String item) {
        jdbc.sql("insert into points (reason) values (?)").param(item).update();
        throw new IllegalStateException("points are down");
    }
}
