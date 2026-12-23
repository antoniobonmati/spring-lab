package springlab.afterthecommit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;
import springlab.testing.Database;

/** Proves what the lesson's "In depth" says. */
@ExtendWith(OutputCaptureExtension.class)
class InDepthTest {

    private static ConfigurableApplicationContext start(Database database, String[] settings, Class<?>... classes) {
        return AfterTheCommitTest.start(database, new ArrayList<>(), classes, settings);
    }

    private static int[] placeAndCount(String[] settings, Class<?>... listeners) {
        Database database = Database.empty();
        var classes = new ArrayList<Class<?>>(List.of(Orders.class));
        classes.addAll(List.of(listeners));
        try (var app = start(database, settings, classes.toArray(Class<?>[]::new))) {
            app.getBean(Orders.class).place("coffee"); // returns normally
            return new int[] {
                AfterTheCommitTest.count(database, "purchase"), AfterTheCommitTest.count(database, "notification")
            };
        }
    }

    private static final String[] NONE = {};

    static class Notes {
        private final NotificationRepository notifications;

        Notes(NotificationRepository notifications) {
            this.notifications = notifications;
        }

        @Transactional
        public void add() {
            notifications.save(new Notification("from a service"));
        }
    }

    static class ServiceListener {
        private final Notes notes;

        ServiceListener(Notes notes) {
            this.notes = notes;
        }

        @TransactionalEventListener
        public void on(OrderPlaced placed) {
            notes.add();
        }
    }

    @Test
    void aTransactionalServiceCalledFromTheListenerLosesTheRowToo() {
        assertThat(placeAndCount(NONE, Notes.class, ServiceListener.class)).containsExactly(1, 0);
    }

    static class AnnotatedListener {
        @TransactionalEventListener
        @Transactional
        public void on(OrderPlaced placed) {}
    }

    @Test
    void springRefusesAPlainTransactionalOnTheListenerItself() {
        assertThatThrownBy(() -> start(Database.empty(), NONE, Orders.class, AnnotatedListener.class))
                .hasStackTraceContaining("must not be annotated with @Transactional unless when declared as "
                        + "REQUIRES_NEW or NOT_SUPPORTED");
    }

    static class IdentityListener {
        private final EntityManager entities;

        IdentityListener(EntityManager entities) {
            this.entities = entities;
        }

        @TransactionalEventListener
        public void on(OrderPlaced placed) {
            entities.persist(new IdentityNote());
        }
    }

    @Test
    void anIdentityColumnDoesNotSaveItEither() {
        Database database = Database.empty();
        try (var app = start(database, NONE, Orders.class, IdentityListener.class)) {
            app.getBean(Orders.class).place("coffee");
            assertThat(AfterTheCommitTest.count(database, "identity_note")).isZero();
        }
    }

    static class FailingListener {
        int called;

        @TransactionalEventListener
        public void on(OrderPlaced placed) {
            called++;
            throw new IllegalStateException("mail server down");
        }
    }

    @Test
    void whatTheListenerThrowsIsLoggedAndNeverReachesTheCaller(CapturedOutput output) {
        assertThat(placeAndCount(NONE, FailingListener.class)).containsExactly(1, 0);
        assertThat(output.getOut()).contains("ERROR", "java.lang.IllegalStateException: mail server down");
    }

    @Test
    void withoutACommitTheListenerIsNotCalled() {
        try (var app = start(Database.empty(), NONE, Orders.class, FailingListener.class)) {
            var listener = app.getBean(FailingListener.class);
            var events = (ApplicationEventPublisher) app;

            // No transaction at all: the event is dropped.
            events.publishEvent(new OrderPlaced("tea"));
            // A transaction that rolls back.
            app.getBean(TransactionTemplate.class).executeWithoutResult(status -> {
                events.publishEvent(new OrderPlaced("tea"));
                status.setRollbackOnly();
            });

            assertThat(listener.called).isZero();
        }
    }

    static class Fallback {
        int called;

        @TransactionalEventListener(fallbackExecution = true)
        public void on(OrderPlaced placed) {
            called++;
        }
    }

    @Test
    void fallbackExecutionRunsItWithoutATransaction() {
        try (var app = start(Database.empty(), NONE, Fallback.class)) {
            app.publishEvent(new OrderPlaced("tea"));
            assertThat(app.getBean(Fallback.class).called).isOne();
        }
    }

    @Test
    void theFirstConnectionIsStillHeldSoRequiresNewNeedsASecond() {
        String[] oneConnection = {
            "--spring.datasource.hikari.maximum-pool-size=1", "--spring.datasource.hikari.connection-timeout=250"
        };
        // The order is saved, the caller is told nothing, and the notification is lost.
        assertThat(placeAndCount(oneConnection, NewTransactionListener.class)).containsExactly(1, 0);
    }
}
