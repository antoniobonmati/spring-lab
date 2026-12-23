package springlab.thesamemessagetwice;

import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
public class PointsRunner implements CommandLineRunner {

    private final Points points;
    private final JdbcClient sql;

    PointsRunner(Points points, JdbcClient sql) {
        this.points = points;
        this.sql = sql;
    }

    @Override
    public void run(String... args) {
        var message = new Message("order-7", "ana", 10);
        points.add(message);
        points.add(message); // delivered again
        int total = sql.sql("select points from account where customer = 'ana'")
                .query(Integer.class)
                .single();
        LoggerFactory.getLogger(PointsRunner.class).info("points: {}", total);
    }
}
