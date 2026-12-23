package springlab.letthedatabasesayno;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
public class CheckThenSave {

    private final JdbcClient database;

    CheckThenSave(JdbcClient database) {
        this.database = database;
    }

    public boolean register(String email) {
        int found = database
                .sql("select count(*) from account "
                        + "where email = ?")
                .param(email)
                .query(Integer.class)
                .single();
        if (found > 0) {
            return false;
        }
        database
                .sql("insert into account (email) "
                        + "values (?)")
                .param(email)
                .update();
        return true;
    }
}
