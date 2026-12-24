package springlab.atransactioninsideanother;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.vendor.HibernateJpaDialect;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.NestedTransactionNotSupportedException;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import springlab.testing.Database;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    static class CheckedPoints implements Points {
        @Override
        @Transactional
        public void add(String item) {
            throw unchecked(new IOException("points are down"));
        }

        @SuppressWarnings("unchecked")
        private static <T extends Throwable> RuntimeException unchecked(Throwable failure) throws T {
            throw (T) failure;
        }
    }

    static class Catching {
        private final JdbcClient jdbc;
        private final Points points;

        Catching(JdbcClient jdbc, Points points) {
            this.jdbc = jdbc;
            this.points = points;
        }

        @Transactional
        public void place() {
            jdbc.sql("insert into orders (item) values ('tea')").update();
            try {
                points.add("tea");
            } catch (Exception failure) {
                // go on without points
            }
        }
    }

    @Test
    void aCheckedExceptionLeavesNoMark() {
        Database database = Database.empty();
        try (var app = ATransactionInsideAnotherTest.start(
                App.class, database, new Class<?>[] {Catching.class, CheckedPoints.class})) {
            app.getBean(Catching.class).place();
            assertThat(ATransactionInsideAnotherTest.count(database, "orders")).isOne();
        }
    }

    @Test
    void theManagerCanLeaveTheDecisionToTheOuterMethod() {
        Database database = Database.empty();
        try (var app = ATransactionInsideAnotherTest.start(
                App.class, database, new Class<?>[] {Orders.class, RequiredPoints.class})) {
            var manager = app.getBean(JdbcTransactionManager.class);
            assertThat(manager.isGlobalRollbackOnParticipationFailure()).isTrue();
            manager.setGlobalRollbackOnParticipationFailure(false);
            app.getBean(Orders.class).place("coffee");
            // Nothing was marked, so the insert of add() is committed with the order.
            assertThat(ATransactionInsideAnotherTest.count(database, "orders")).isOne();
            assertThat(ATransactionInsideAnotherTest.count(database, "points")).isOne();
        }
    }

    @Test
    void requiresNewWaitsForASecondConnectionWhileHoldingTheFirst() {
        try (var app = ATransactionInsideAnotherTest.start(
                App.class,
                Database.empty(),
                new Class<?>[] {Orders.class, RequiresNewPoints.class},
                "--spring.datasource.hikari.maximum-pool-size=1",
                "--spring.datasource.hikari.connection-timeout=250")) {
            assertThatThrownBy(() -> app.getBean(Orders.class).place("coffee"))
                    .isInstanceOf(CannotCreateTransactionException.class);
        }
    }

    @Test
    void thePoolWaitsThirtySecondsByDefault() {
        try (var app = ATransactionInsideAnotherTest.start(App.class, Database.empty(), new Class<?>[0])) {
            var pool = (HikariDataSource) app.getBean(DataSource.class);
            assertThat(pool.getConnectionTimeout()).isEqualTo(30_000);
        }
    }

    /** The same application with JPA left on: its transaction manager is JpaTransactionManager. */
    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class WithJpa {}

    @Test
    void nestedDoesNotWorkWithJpaEvenWhenTheManagerAllowsIt() {
        try (var app = ATransactionInsideAnotherTest.start(
                WithJpa.class, Database.empty(), new Class<?>[] {Orders.class, NestedPoints.class})) {
            var manager = app.getBean(JpaTransactionManager.class);
            assertThat(manager.isNestedTransactionAllowed()).isFalse();
            assertThatThrownBy(() -> app.getBean(Orders.class).place("coffee"))
                    .isInstanceOf(NestedTransactionNotSupportedException.class);

            // Spring's class for Hibernate, not a Hibernate dialect.
            assertThat(manager.getJpaDialect()).isExactlyInstanceOf(HibernateJpaDialect.class);
            manager.setNestedTransactionAllowed(true);
            assertThatThrownBy(() -> app.getBean(Orders.class).place("coffee"))
                    .isInstanceOf(NestedTransactionNotSupportedException.class)
                    .hasMessageContaining("JpaDialect does not support savepoints");
        }
    }

    @Test
    void aSavepointAlsoSurvivesAStatementPostgresRefused() {
        Database database = Database.empty();
        try (var app = ATransactionInsideAnotherTest.start(App.class, database, new Class<?>[0])) {
            var jdbc = app.getBean(JdbcClient.class);
            var outer = app.getBean(TransactionTemplate.class);
            var nested = new TransactionTemplate(app.getBean(JdbcTransactionManager.class));
            nested.setPropagationBehavior(TransactionDefinition.PROPAGATION_NESTED);
            outer.executeWithoutResult(status -> {
                assertThatThrownBy(() -> nested.executeWithoutResult(
                                inner -> jdbc.sql("insert into nowhere values (1)").update()))
                        .isInstanceOf(DataAccessException.class);
                jdbc.sql("insert into orders (item) values ('tea')").update();
            });
            assertThat(ATransactionInsideAnotherTest.count(database, "orders")).isOne();

            // Without the savepoint, the same transaction can do nothing more.
            outer.executeWithoutResult(status -> {
                assertThatThrownBy(() -> jdbc.sql("insert into nowhere values (1)").update())
                        .isInstanceOf(DataAccessException.class);
                assertThatThrownBy(() -> jdbc.sql("insert into orders (item) values ('tea')").update())
                        .hasStackTraceContaining("current transaction is aborted");
                status.setRollbackOnly();
            });
        }
    }
}
