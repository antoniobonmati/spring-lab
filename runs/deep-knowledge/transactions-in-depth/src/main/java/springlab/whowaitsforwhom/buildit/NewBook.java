package springlab.whowaitsforwhom.buildit;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NewBook {

    private final JdbcClient jdbc;

    NewBook(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW) // another transaction, on another connection
    public void add(String title) {
        // If it has to wait, fail after two seconds instead of waiting forever.
        jdbc.sql("set local lock_timeout = '2s'").update();
        jdbc.sql("insert into book (id, author_id, title) values (2, 1, ?)").param(title).update();
    }
}
