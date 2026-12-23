package springlab.wheredoesitbegin;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Enroller {

    private final JdbcClient database;
    private final Billing billing;

    Enroller(JdbcClient database, Billing billing) {
        this.database = database;
        this.billing = billing;
    }

    @Transactional
    public void enrol(String student) {
        database.sql("insert into enrolment (student) values (?)")
                .param(student)
                .update();
        billing.invoice(student);
    }
}
