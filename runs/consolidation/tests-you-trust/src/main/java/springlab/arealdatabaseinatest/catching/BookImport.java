package springlab.arealdatabaseinatest.catching;

import java.util.List;
import org.springframework.dao.DuplicateKeyException;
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
            try {
                added += db.sql("insert into book (title) values (?)")
                        .param(title)
                        .update();
            } catch (DuplicateKeyException listedTwice) {
                // It is there already: go on with the next one.
            }
        }
        return added;
    }
}
