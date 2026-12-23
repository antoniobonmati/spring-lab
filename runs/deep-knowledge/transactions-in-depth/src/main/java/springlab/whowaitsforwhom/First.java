package springlab.whowaitsforwhom;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class First {

    private final JdbcClient jdbc;
    private final AuthorRepository authors;

    First(JdbcClient jdbc, AuthorRepository authors) {
        this.jdbc = jdbc;
        this.authors = authors;
    }

    @Transactional
    public void lockAndKeep(Hold hold, Runnable meanwhile) {
        switch (hold) {
            case UPDATE -> jdbc.sql("update author set name = 'Ann' where id = 1").update();
            case FOR_UPDATE -> jdbc.sql("select name from author where id = 1 for update")
                    .query(String.class)
                    .single();
            case PESSIMISTIC_WRITE -> authors.findWithLockById(1).orElseThrow();
        }
        meanwhile.run(); // still not committed
    }
}
