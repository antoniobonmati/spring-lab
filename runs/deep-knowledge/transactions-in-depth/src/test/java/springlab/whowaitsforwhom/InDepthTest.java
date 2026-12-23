package springlab.whowaitsforwhom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import org.junit.jupiter.api.Test;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.jdbc.UncategorizedSQLException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;
import springlab.testing.Database;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @Test
    void updatingAUniqueColumnTakesTheStrongerLock() {
        Database database = Database.empty();
        var watching = new Watching(database);
        try (var app = WhoWaitsForWhomTest.start(database, Second.class)) {
            var jdbc = app.getBean(JdbcClient.class);
            var inserted = new ArrayList<CompletableFuture<Void>>();
            app.getBean(TransactionTemplate.class).executeWithoutResult(status -> {
                jdbc.sql("update author set email = 'ann@example.com' where id = 1").update();
                assertThat(watching.rowLock()).isEqualTo("Update");
                inserted.add(CompletableFuture.runAsync(() -> app.getBean(Second.class).tries(Act.INSERT_BOOK)));
                assertThat(watching.waitsFor(inserted.getFirst())).isEqualTo("ShareLock on transactionid");
            });
            inserted.getFirst().join();
        }
    }

    @Test
    void twoTransactionsThatLockInOppositeOrderDeadlockAndOneIsAborted() {
        Database database = Database.empty();
        try (var app = WhoWaitsForWhomTest.start(database)) {
            var jdbc = app.getBean(JdbcClient.class);
            var transaction = app.getBean(TransactionTemplate.class);
            jdbc.sql("insert into author (id, name) values (2, 'Bea')").update();
            assertThat(jdbc.sql("show deadlock_timeout").query(String.class).single()).isEqualTo("1s");
            var bothHoldOne = new CountDownLatch(2);
            var all = new ArrayList<CompletableFuture<Void>>();
            for (List<Integer> order : List.of(List.of(1, 2), List.of(2, 1))) {
                all.add(CompletableFuture.runAsync(() -> transaction.executeWithoutResult(status -> {
                    lock(jdbc, order.getFirst());
                    bothHoldOne.countDown();
                    await(bothHoldOne);
                    lock(jdbc, order.getLast());
                })));
            }
            List<Throwable> failures = new ArrayList<>();
            for (var one : all) {
                one.handle((done, failure) -> failure == null || failures.add(failure.getCause())).join();
            }
            // One of the two, whichever it is.
            assertThat(failures).singleElement().isInstanceOf(PessimisticLockingFailureException.class);
            assertThat(failures.getFirst()).hasStackTraceContaining("deadlock detected");
        }
    }

    @Test
    void aWaiterWaitsForeverUnlessLockTimeoutSaysOtherwise() {
        Database database = Database.empty();
        try (var app = WhoWaitsForWhomTest.start(database)) {
            var jdbc = app.getBean(JdbcClient.class);
            var transaction = app.getBean(TransactionTemplate.class);
            assertThat(jdbc.sql("show lock_timeout").query(String.class).single()).isEqualTo("0");
            transaction.executeWithoutResult(status -> {
                lock(jdbc, 1);
                var other = CompletableFuture.runAsync(() -> transaction.executeWithoutResult(inner -> {
                    jdbc.sql("set local lock_timeout = '100ms'").update();
                    lock(jdbc, 1);
                }));
                assertThatThrownBy(other::join)
                        .hasCauseInstanceOf(UncategorizedSQLException.class)
                        .hasStackTraceContaining("canceling statement due to lock timeout");
            });
        }
    }

    private static void lock(JdbcClient jdbc, int author) {
        jdbc.sql("select name from author where id = ? for update").param(author).query(String.class).single();
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException failure) {
            throw new IllegalStateException(failure);
        }
    }
}
