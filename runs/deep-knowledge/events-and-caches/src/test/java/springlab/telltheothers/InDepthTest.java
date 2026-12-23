package springlab.telltheothers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    record Order66(String item) {}

    record Receipt(String item) {}

    static final List<String> CALLS = new ArrayList<>();

    static class First {
        @EventListener
        @Order(1)
        void on(Order66 order) {
            CALLS.add("first on " + Thread.currentThread().getName());
        }
    }

    static class Failing {
        @EventListener
        @Order(2)
        void on(Order66 order) {
            CALLS.add("failing");
            throw new IllegalStateException("mail server down");
        }
    }

    static class Last {
        @EventListener
        @Order(3)
        void on(Order66 order) {
            CALLS.add("last");
        }
    }

    private static ConfigurableApplicationContext start(Class<?>... listeners) {
        CALLS.clear();
        return TellTheOthersTest.start(new ArrayList<>(), listeners);
    }

    @Test
    void publishingCallsTheListenersInOrderOnTheSameThreadBeforeItReturns() {
        try (var app = start(Last.class, First.class)) {
            app.publishEvent(new Order66("coffee"));
            CALLS.add("returned");
            assertThat(CALLS)
                    .containsExactly("first on " + Thread.currentThread().getName(), "last", "returned");
        }
    }

    @Test
    void aListenerThatThrowsStopsTheRestAndThePublisherGetsTheException() {
        try (var app = start(Last.class, Failing.class, First.class)) {
            assertThatThrownBy(() -> app.publishEvent(new Order66("coffee"))).hasMessage("mail server down");
            assertThat(CALLS).hasSize(2).doesNotContain("last");
        }
    }

    @Test
    void thrownInsideATransactionItRollsTheWorkBack() {
        try (var app = start(Failing.class)) {
            var sql = app.getBean(JdbcClient.class);
            sql.sql("create table orders (item text)").update();
            var transaction = app.getBean(TransactionTemplate.class);
            assertThatThrownBy(() -> transaction.executeWithoutResult(status -> {
                        sql.sql("insert into orders (item) values ('coffee')").update();
                        app.publishEvent(new Order66("coffee"));
                    }))
                    .hasMessage("mail server down");
            assertThat(sql.sql("select count(*) from orders").query(Integer.class).single())
                    .isZero();
        }
    }

    static class Cashier {
        @EventListener
        Receipt on(Order66 order) {
            return new Receipt(order.item());
        }
    }

    static class Printer {
        @EventListener
        void on(Receipt receipt) {
            CALLS.add("printed " + receipt.item());
        }
    }

    @Test
    void whatAListenerReturnsIsPublishedAsAnEvent() {
        try (var app = start(Cashier.class, Printer.class)) {
            app.publishEvent(new Order66("coffee"));
            assertThat(CALLS).containsExactly("printed coffee");
        }
    }

    static class Early {
        final org.springframework.context.ApplicationEventPublisher events;

        Early(org.springframework.context.ApplicationEventPublisher events) {
            this.events = events;
            events.publishEvent(new Order66("from a constructor"));
        }
    }

    @Test
    void fromAConstructorItIsMissedToo() {
        try (var app = start(First.class, Early.class)) {
            assertThat(CALLS).isEmpty();
        }
    }
}
