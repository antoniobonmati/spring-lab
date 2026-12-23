package springlab.thesamemessagetwice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Entity;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Persistable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.transaction.TransactionExecution;
import org.springframework.transaction.TransactionExecutionListener;
import org.springframework.transaction.support.TransactionTemplate;
import springlab.testing.Database;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    private static final Message MESSAGE = new Message("order-7", "ana", 10);

    @Entity
    @Table(name = "handled")
    static class AlwaysNew implements Persistable<String> {

        @Id
        private String id;

        protected AlwaysNew() {}

        AlwaysNew(String id) {
            this.id = id;
        }

        @Override
        public String getId() {
            return id;
        }

        @Override
        public boolean isNew() {
            return true;
        }
    }

    @Test
    void anEntityThatSaysItIsNewIsInsertedAndTheSecondTimeFails() {
        Database database = Database.empty();
        try (var app = TheSameMessageTwiceTest.start(database)) {
            var repository = new JpaRepositoryFactory(SharedEntityManagerCreator.createSharedEntityManager(
                            app.getBean(EntityManagerFactory.class)))
                    .getRepository(AlwaysNewRepository.class);
            var transaction = app.getBean(TransactionTemplate.class);
            transaction.executeWithoutResult(status -> repository.save(new AlwaysNew("order-7")));

            assertThatThrownBy(() -> transaction.executeWithoutResult(
                            status -> repository.save(new AlwaysNew("order-7"))))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    interface AlwaysNewRepository extends JpaRepository<AlwaysNew, String> {}

    /** Holds the first commit until the test lets it go on. */
    static class HoldFirstCommit implements TransactionExecutionListener {
        final CountDownLatch reached = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        private final AtomicBoolean armed = new AtomicBoolean(true);

        @Override
        public void beforeCommit(TransactionExecution transaction) {
            if (armed.compareAndSet(true, false)) {
                reached.countDown();
                await(release);
            }
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(20, TimeUnit.SECONDS)) throw new IllegalStateException("never released");
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void ofTwoConsumersAtOnceTheSecondWaitsAndThenInsertsNothing() {
        Database database = Database.empty();
        var hold = new HoldFirstCommit();
        try (var app = new SpringApplicationBuilder(App.class)
                .sources(InsertFirst.class)
                .initializers(context -> context.getBeanFactory().registerSingleton("hold", hold))
                .run(database.settings(TheSameMessageTwiceTest.SCHEMA))) {
            var points = app.getBean(Points.class);
            var first = CompletableFuture.runAsync(() -> points.add(MESSAGE));
            await(hold.reached);
            var second = CompletableFuture.runAsync(() -> points.add(MESSAGE));

            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
            while (database.sql()
                            .sql("select count(*) from pg_stat_activity where wait_event_type = 'Lock'")
                            .query(Integer.class)
                            .single()
                    == 0) {
                assertThat(System.nanoTime()).isLessThan(deadline);
                Thread.onSpinWait();
            }
            assertThat(second).isNotDone();
            hold.release.countDown();
            first.join();
            second.join();

            assertThat(TheSameMessageTwiceTest.anas(database)).isEqualTo(10);
        }
    }

    @Test
    void whenTheWorkRollsBackTheIdIsForgottenWithIt() {
        Database database = Database.empty();
        try (var app = TheSameMessageTwiceTest.start(database, InsertFirst.class)) {
            // Ana has no points to take away, and the table refuses fewer than none.
            assertThatThrownBy(() -> app.getBean(Points.class).add(new Message("order-8", "ana", -10)))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThat(database.sql().sql("select count(*) from handled").query(Integer.class).single())
                    .isZero();
        }
    }
}
