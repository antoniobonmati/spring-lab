package springlab.saveandsendtogether;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.config.ScheduledTaskHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import springlab.testing.Database;

/** Proves what the lesson's "In depth" says. */
@ExtendWith(OutputCaptureExtension.class)
class InDepthTest {

    private static ConfigurableApplicationContext start(
            Database database, FakeWarehouse warehouse, String delay, Class<?>... classes) {
        return new SpringApplicationBuilder(App.class)
                .sources(classes)
                .run(SaveAndSendTogetherTest.settings(database, warehouse, "--relay.delay=" + delay));
    }

    private static int count(Database database, String where) {
        return database.sql().sql("select count(*) from " + where).query(Integer.class).single();
    }

    @Test
    void sentInsideTheTransactionItLeavesBeforeTheOrderExists() {
        Database database = Database.empty();
        try (var warehouse = new FakeWarehouse();
                var app = start(database, warehouse, "1h", Warehouse.class)) {
            app.getBean(TransactionTemplate.class).executeWithoutResult(status -> {
                app.getBean(JdbcClient.class).sql("insert into orders (item) values ('coffee')").update();
                app.getBean(Warehouse.class).send("coffee");
                status.setRollbackOnly(); // or a commit that fails
            });

            assertThat(warehouse.messages).containsExactly("coffee");
            assertThat(count(database, "orders")).isZero();
        }
    }

    @Test
    void aScheduledRunThatThrowsIsLoggedAndRunAgainAtItsNextTime(CapturedOutput output) {
        Database database = Database.empty();
        try (var warehouse = new FakeWarehouse()) {
            var refused = new AtomicBoolean();
            warehouse.onMessage = () -> refused.compareAndSet(false, true) ? 500 : 202;
            try (var app = start(database, warehouse, "100ms", SaveToOutbox.class, Relay.class, Warehouse.class)) {
                app.getBean(Orders.class).place("coffee");
                SaveAndSendTogetherTest.await(() -> count(database, "outbox where sent") == 1);
            }
            assertThat(warehouse.messages).containsExactly("coffee", "coffee");
            assertThat(output.getOut()).contains("Unexpected error occurred in scheduled task");
        }
    }

    /** The application of the lesson, without @EnableScheduling. */
    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class NotScheduling {}

    @Test
    void withoutEnableSchedulingNothingIsScheduled() {
        Database database = Database.empty();
        try (var warehouse = new FakeWarehouse()) {
            var settings = SaveAndSendTogetherTest.settings(database, warehouse);
            try (var app = new SpringApplicationBuilder(NotScheduling.class)
                    .sources(Relay.class, Warehouse.class)
                    .run(settings)) {
                assertThat(app.getBeansOfType(ScheduledTaskHolder.class)).isEmpty();
            }
            try (var app = start(database, warehouse, "1h", Relay.class, Warehouse.class)) {
                assertThat(app.getBeansOfType(ScheduledTaskHolder.class).values())
                        .flatExtracting(ScheduledTaskHolder::getScheduledTasks)
                        .hasSize(1);
            }
        }
    }

    /** The relay of one copy of the shop, made to lock the rows it is sending. */
    static class LockingRelay {

        private final JdbcClient sql;
        private final Warehouse warehouse;

        LockingRelay(JdbcClient sql, Warehouse warehouse) {
            this.sql = sql;
            this.warehouse = warehouse;
        }

        @Transactional
        public void sendWaiting() {
            for (var id : sql.sql("select id from outbox where not sent order by id for update skip locked")
                    .query(Integer.class)
                    .list()) {
                warehouse.send("coffee");
                sql.sql("update outbox set sent = true where id = ?").param(id).update();
            }
        }
    }

    @Test
    void twoCopiesBothSendTheSameRow() {
        assertThat(messagesWithTwoRelaysAtOnce(Relay.class, app -> app.getBean(Relay.class)::sendWaiting))
                .isEqualTo(2);
    }

    @Test
    void lockingTheRowsAndSkippingLockedOnesSendsItOnce() {
        assertThat(messagesWithTwoRelaysAtOnce(
                        LockingRelay.class, app -> app.getBean(LockingRelay.class)::sendWaiting))
                .isOne();
    }

    private interface Relaying {
        Runnable of(ConfigurableApplicationContext app);
    }

    /** One relay is held while the warehouse has its message, and a second one runs meanwhile. */
    private static int messagesWithTwoRelaysAtOnce(Class<?> relay, Relaying relaying) {
        Database database = Database.empty();
        var arrived = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        try (var warehouse = new FakeWarehouse()) {
            var first = new AtomicBoolean(true);
            warehouse.onMessage = () -> {
                if (first.compareAndSet(true, false)) {
                    arrived.countDown();
                    await(release);
                }
                return 202;
            };
            try (var app = start(database, warehouse, "1h", SaveToOutbox.class, relay, Warehouse.class)) {
                app.getBean(Orders.class).place("coffee");
                var one = CompletableFuture.runAsync(relaying.of(app));
                await(arrived);
                relaying.of(app).run();
                release.countDown();
                one.join();
            }
            return warehouse.messages.size();
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            assertThat(latch.await(20, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}
