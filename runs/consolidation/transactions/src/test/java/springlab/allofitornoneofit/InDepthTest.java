package springlab.allofitornoneofit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import springlab.allofitornoneofit.AllOfItOrNoneOfItTest.Account;
import springlab.transactions.Database;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    private static final String TAKE = "update account set balance = balance - 30 "
            + "where owner = 'Ana'";

    @Test
    void nobodyElseSeesAChangeBeforeTheCommit() {
        Database database = Database.empty();
        try (var app = start(database)) {
            var own = app.getBean(JdbcClient.class);
            transaction(app).executeWithoutResult(status -> {
                own.sql(TAKE).update();

                assertThat(balanceOfAna(own)).isEqualTo(70);
                assertThat(balanceOfAna(database.sql())).isEqualTo(100);
            });
            assertThat(balanceOfAna(database.sql())).isEqualTo(70);
        }
    }

    @Test
    void rollbackOnlyUndoesWithoutAnException() {
        Database database = Database.empty();
        try (var app = start(database)) {
            var own = app.getBean(JdbcClient.class);
            transaction(app).executeWithoutResult(status -> {
                own.sql(TAKE).update();
                status.setRollbackOnly();
            });

            assertThat(balanceOfAna(database.sql())).isEqualTo(100);
        }
    }

    @Test
    void afterAStatementTheDatabaseRefusedTheCommitKeepsNothing() {
        Database database = Database.empty();
        try (var app = start(database)) {
            var own = app.getBean(JdbcClient.class);
            // Ends normally: nothing is thrown, not even by the commit.
            transaction(app).executeWithoutResult(status -> {
                own.sql(TAKE).update();
                try {
                    // Breaks the check on the balance: the database itself says no.
                    own.sql("update account set balance = -1 where owner = 'Ben'").update();
                } catch (DataIntegrityViolationException caught) {
                    // Swallowed, as in the lesson.
                }
            });

            assertThat(balanceOfAna(database.sql())).isEqualTo(100);
        }
    }

    @Test
    void oneStatementIsAllOrNothingWithoutATransactionOfYours() {
        Database database = Database.empty();
        try (var app = start(database)) {
            // One row would become negative, so the other one does not change either.
            assertThatThrownBy(() -> app.getBean(JdbcClient.class)
                            .sql("update account set balance = balance - 60")
                            .update())
                    .isInstanceOf(DataIntegrityViolationException.class);

            assertThat(AllOfItOrNoneOfItTest.accounts(database))
                    .containsExactly(new Account("Ana", 100), new Account("Ben", 50));
        }
    }

    private static int balanceOfAna(JdbcClient database) {
        return database.sql("select balance from account where owner = 'Ana'")
                .query(Integer.class)
                .single();
    }

    private static TransactionTemplate transaction(ConfigurableApplicationContext app) {
        return new TransactionTemplate(app.getBean(PlatformTransactionManager.class));
    }

    private static ConfigurableApplicationContext start(Database database) {
        return new SpringApplicationBuilder(BankApp.class)
                .web(WebApplicationType.NONE)
                .run(database.settings(AllOfItOrNoneOfItTest.V1));
    }
}
