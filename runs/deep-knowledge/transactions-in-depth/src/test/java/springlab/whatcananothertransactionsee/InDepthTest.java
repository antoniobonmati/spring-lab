package springlab.whatcananothertransactionsee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import springlab.testing.Database;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    record Inside(JdbcClient jdbc, SomebodyElse other, JdbcTransactionManager manager) {
        int price() {
            return jdbc.sql("select price from product where id = 1").query(Integer.class).single();
        }

        String level() {
            return jdbc.sql("select current_setting('transaction_isolation')").query(String.class).single();
        }

        void otherWrites() {
            other.changesThePrice();
            other.commits();
        }
    }

    interface Work {
        void in(Inside inside);
    }

    private static int inTransaction(int isolation, Work work) {
        Database database = Database.empty();
        try (var app = WhatCanAnotherTransactionSeeTest.start(database);
                var other = new SomebodyElse(app.getBean(DataSource.class))) {
            var manager = app.getBean(JdbcTransactionManager.class);
            var transaction = new TransactionTemplate(manager);
            transaction.setIsolationLevel(isolation);
            transaction.executeWithoutResult(
                    status -> work.in(new Inside(app.getBean(JdbcClient.class), other, manager)));
            return WhatCanAnotherTransactionSeeTest.stored(database);
        }
    }

    @Test
    void anyFirstStatementTakesTheSnapshot() {
        inTransaction(TransactionDefinition.ISOLATION_REPEATABLE_READ, inside -> {
            inside.jdbc().sql("select 1").query(Integer.class).single();
            inside.otherWrites();
            assertThat(inside.price()).isEqualTo(10);
        });
    }

    @Test
    void postgresReportsReadUncommittedAndReadsOnlyCommittedRows() {
        inTransaction(TransactionDefinition.ISOLATION_READ_UNCOMMITTED, inside -> {
            inside.other().changesThePrice();
            assertThat(inside.level()).isEqualTo("read uncommitted");
            assertThat(inside.price()).isEqualTo(10);
            inside.other().commits();
        });
        inTransaction(TransactionDefinition.ISOLATION_DEFAULT,
                inside -> assertThat(inside.level()).isEqualTo("read committed"));
    }

    @Test
    void writingARowThatChangedSinceTheSnapshotIsRefused() {
        assertThatThrownBy(() -> inTransaction(TransactionDefinition.ISOLATION_REPEATABLE_READ, inside -> {
                    inside.price();
                    inside.otherWrites();
                    inside.jdbc().sql("update product set price = price + 1 where id = 1").update();
                }))
                .isInstanceOf(CannotAcquireLockException.class)
                .hasStackTraceContaining("could not serialize access due to concurrent update");

        // At the default level the same update works on the newest row.
        int stored = inTransaction(TransactionDefinition.ISOLATION_DEFAULT, inside -> {
            inside.price();
            inside.otherWrites();
            inside.jdbc().sql("update product set price = price + 1 where id = 1").update();
        });
        assertThat(stored).isEqualTo(13);
    }

    @Test
    void theIsolationOfAJoiningMethodIsIgnoredUnlessTheManagerValidatesIt() {
        inTransaction(TransactionDefinition.ISOLATION_DEFAULT, inside -> {
            var inner = new TransactionTemplate(inside.manager());
            inner.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
            assertThat(inside.manager().isValidateExistingTransaction()).isFalse();
            inner.executeWithoutResult(status -> assertThat(inside.level()).isEqualTo("read committed"));

            inside.manager().setValidateExistingTransaction(true);
            assertThatThrownBy(() -> inner.executeWithoutResult(status -> {}))
                    .isInstanceOf(IllegalTransactionStateException.class);
        });
    }
}
