package springlab.howmanyconnections;

import static org.assertj.core.api.Assertions.assertThat;

import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import springlab.testing.Database;
import springlab.testing.OtherService;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @RestController
    static class OnlyTheCourier {
        private final Courier courier;

        OnlyTheCourier(Courier courier) {
            this.courier = courier;
        }

        @GetMapping("/days")
        int days() {
            return courier.days("coffee");
        }
    }

    @RestController
    static class TransactionWithNoQuery {
        private final Courier courier;

        TransactionWithNoQuery(Courier courier) {
            this.courier = courier;
        }

        @Transactional
        @GetMapping("/days")
        int days() {
            return courier.days("coffee");
        }
    }

    @RestController
    static class QueryOutsideATransaction {
        private final EntityManager entities;
        private final Courier courier;

        QueryOutsideATransaction(EntityManager entities, Courier courier) {
            this.entities = entities;
            this.courier = courier;
        }

        @GetMapping("/days")
        int days() {
            entities.createQuery("select count(p) from Product p", Long.class).getSingleResult();
            return courier.days("coffee");
        }
    }

    @Test
    void thePoolHasTenConnectionsAndARequestWaitsThirtySecondsByDefault() {
        try (var app = new SpringApplicationBuilder(App.class).run(Database.empty().settings())) {
            HikariDataSource pool = HowManyConnectionsTest.dataSource(app);
            // The pool fills in these values when it starts.
            pool.getHikariPoolMXBean();
            assertThat(pool.getMaximumPoolSize()).isEqualTo(10);
            assertThat(pool.getConnectionTimeout()).isEqualTo(30_000);
        }
    }

    @Test
    void springTellsHibernateToKeepTheConnectionOnceItHasIt() {
        try (var app = new SpringApplicationBuilder(App.class).run(Database.empty().settings())) {
            assertThat(app.getBean(EntityManagerFactory.class).getProperties())
                    .extractingByKey("hibernate.connection.handling_mode")
                    .hasToString("DELAYED_ACQUISITION_AND_HOLD");
        }
    }

    /** What the pool holds while one request waits for the courier. */
    private static int heldWhileWaiting(String path, Class<?> controller, String... more) {
        var arrived = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        try (var courier = new OtherService((asked, body) -> {
                    arrived.countDown();
                    HowManyConnectionsTest.hold(release);
                    return new OtherService.Reply(200, "2");
                });
                var app = start(courier, controller, more)) {
            var request = HowManyConnectionsTest.get(app, path);
            await(arrived);
            int held = HowManyConnectionsTest.dataSource(app).getHikariPoolMXBean().getActiveConnections();
            release.countDown();
            assertThat(request.join()).isEqualTo(200);
            return held;
        }
    }

    private static ConfigurableApplicationContext start(OtherService courier, Class<?> controller, String... more) {
        var app = new SpringApplicationBuilder(App.class).sources(Catalog.class, Courier.class, controller);
        if (controller == ShopController.class) app.sources(ReadThenAsk.class);
        return HowManyConnectionsTest.start(courier, app, more);
    }

    private static void await(CountDownLatch latch) {
        try {
            assertThat(latch.await(20, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void aRequestThatSendsNoQueryAndBeginsNoTransactionTakesNoConnection() {
        assertThat(heldWhileWaiting("/days", OnlyTheCourier.class)).isZero();
    }

    @Test
    void aTransactionTakesItsConnectionWhenItBeginsBeforeAnyQuery() {
        assertThat(heldWhileWaiting("/days", TransactionWithNoQuery.class)).isOne();
    }

    @Test
    void aQueryOutsideATransactionTakesAConnectionThatIsKeptTooWithOpenInView() {
        assertThat(heldWhileWaiting("/days", QueryOutsideATransaction.class)).isOne();
    }

    @Test
    void hibernateCanBeToldToReleaseAfterEachTransaction() {
        assertThat(heldWhileWaiting("/quotes/coffee", ShopController.class)).isOne();
        assertThat(heldWhileWaiting(
                        "/quotes/coffee",
                        ShopController.class,
                        "--spring.jpa.properties.hibernate.connection.handling_mode="
                                + "DELAYED_ACQUISITION_AND_RELEASE_AFTER_TRANSACTION"))
                .isZero();
    }

    @Test
    void whenTheWaitRunsOutTheRequestFails() {
        var release = new CountDownLatch(1);
        var arrived = new CountDownLatch(1);
        try (var courier = new OtherService((path, body) -> {
                    arrived.countDown();
                    HowManyConnectionsTest.hold(release);
                    return new OtherService.Reply(200, "2");
                });
                var app = start(
                        courier,
                        ShopController.class,
                        "--spring.datasource.hikari.maximum-pool-size=1",
                        "--spring.datasource.hikari.connection-timeout=250")) {
            var quote = HowManyConnectionsTest.get(app, "/quotes/coffee");
            await(arrived);

            assertThat(HowManyConnectionsTest.get(app, "/stock/coffee").join()).isEqualTo(500);
            release.countDown();
            assertThat(quote.join()).isEqualTo(200);
        }
    }
}
