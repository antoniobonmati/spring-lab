package springlab.whowaitsforwhom;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Second {

    private final JdbcClient jdbc;

    Second(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public void tries(Act act) {
        switch (act) {
            case READ -> jdbc.sql("select name from author where id = 1").query(String.class).single();
            case UPDATE -> jdbc.sql("update author set name = 'Bea' where id = 1").update();
            case INSERT_BOOK -> jdbc.sql("insert into book (id, author_id, title) values (1, 1, 'Dune')")
                    .update();
        }
    }
}
