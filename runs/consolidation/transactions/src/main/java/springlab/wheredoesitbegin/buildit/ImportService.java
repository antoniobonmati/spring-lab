package springlab.wheredoesitbegin.buildit;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ImportService {

    private final JdbcClient database;

    ImportService(JdbcClient database) {
        this.database = database;
    }

    /** The boundary is here, on the method that others call. */
    @Transactional
    public void importAll(List<String> titles) {
        titles.forEach(this::save);
    }

    private void save(String title) {
        database.sql("insert into book (title) values (?)")
                .param(title)
                .update();
    }
}
