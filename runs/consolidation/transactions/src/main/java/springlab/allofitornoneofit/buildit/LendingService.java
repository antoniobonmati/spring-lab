package springlab.allofitornoneofit.buildit;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LendingService {

    private final JdbcClient database;

    LendingService(JdbcClient database) {
        this.database = database;
    }

    @Transactional
    public void lend(long book, String member) {
        database.sql("update book set borrower = ? where id = ?")
                .params(member, book)
                .update();
        int counted = database
                .sql("update member set loans = loans + 1 "
                        + "where name = ? and not blocked")
                .param(member)
                .update();
        if (counted == 0) {
            throw new IllegalStateException(member + " may not borrow");
        }
    }
}
