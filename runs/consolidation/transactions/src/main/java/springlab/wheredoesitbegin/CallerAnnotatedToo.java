package springlab.wheredoesitbegin;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CallerAnnotatedToo implements SignUp {

    private final JdbcClient database;
    private final Billing billing;

    CallerAnnotatedToo(JdbcClient database, Billing billing) {
        this.database = database;
        this.billing = billing;
    }

    @Override
    @Transactional
    public void signUp(String student) {
        enrol(student);
    }

    @Transactional
    public void enrol(String student) {
        database.sql("insert into enrolment (student) values (?)")
                .param(student)
                .update();
        billing.invoice(student);
    }
}
