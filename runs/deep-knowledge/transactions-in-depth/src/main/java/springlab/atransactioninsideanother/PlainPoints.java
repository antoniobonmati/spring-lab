package springlab.atransactioninsideanother;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
public class PlainPoints implements Points {

    private final JdbcClient jdbc;

    PlainPoints(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void add(String item) {
        jdbc.sql("insert into points (reason) values (?)").param(item).update();
        throw new IllegalStateException("points are down");
    }
}
