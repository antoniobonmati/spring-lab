package springlab.arealdatabaseinatest.onconflict;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookImport {

    private final JdbcClient db;

    BookImport(JdbcClient db) {
        this.db = db;
    }

    @Transactional
    public int add(List<String> titles) {
        int added = 0;
        for (String title : titles) {
            added += db.sql("insert into book (title) values (?) on conflict do nothing")
                    .param(title)
                    .update();
        }
        return added;
    }
}
