package springlab.thecallthatskipsthetransaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.junit.jupiter.api.Test;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    static class Plain {
        private final JdbcClient jdbc;
        private final TransactionTemplate transaction;

        Plain(JdbcClient jdbc, TransactionTemplate transaction) {
            this.jdbc = jdbc;
            this.transaction = transaction;
        }

        public void place() {
            save();
        }

        @Transactional
        public void save() {
            insert();
        }

        public void placeWithTemplate() {
            transaction.executeWithoutResult(status -> insert());
        }

        private void insert() {
            jdbc.sql("insert into orders (item) values ('tea')").update();
            throw new IllegalStateException("payment refused");
        }
    }

    @Test
    void fromAMethodWithoutAnnotationThereIsNoTransactionAtAll() {
        try (var app = TheCallThatSkipsTheTransactionTest.start(Plain.class)) {
            assertThatThrownBy(app.getBean(Plain.class)::place).hasMessage("payment refused");
            assertThat(TheCallThatSkipsTheTransactionTest.count(app, "orders")).isEqualTo(1);
        }
    }

    @Test
    void aTransactionTemplateNeedsNoProxy() {
        try (var app = TheCallThatSkipsTheTransactionTest.start(Plain.class)) {
            assertThatThrownBy(app.getBean(Plain.class)::placeWithTemplate).hasMessage("payment refused");
            assertThat(TheCallThatSkipsTheTransactionTest.count(app, "orders")).isZero();
        }
    }

    @EnableCaching
    static class Caching {
        @Bean
        ConcurrentMapCacheManager cacheManager() {
            return new ConcurrentMapCacheManager();
        }
    }

    static class Prices {
        int looked;

        @Cacheable("prices")
        public String price() {
            looked++;
            return "3 euros";
        }

        public void twice() {
            price();
            price();
        }

        public int looked() {
            return looked;
        }
    }

    @Test
    void theSameHappensToOtherAnnotationsThatWorkThroughAProxy() {
        try (var app = TheCallThatSkipsTheTransactionTest.start(Caching.class, Prices.class)) {
            var prices = app.getBean(Prices.class);
            prices.twice();
            assertThat(prices.looked()).isEqualTo(2);
        }
    }

    @EnableAsync
    static class Background {}

    static class Mail {
        Thread sentOn;

        @Async
        public void send() {
            sentOn = Thread.currentThread();
        }

        public Thread sendMyself() {
            send();
            return sentOn;
        }
    }

    @Test
    void anAsyncCallOnThisStaysOnTheSameThread() {
        try (var app = TheCallThatSkipsTheTransactionTest.start(Background.class, Mail.class)) {
            assertThat(app.getBean(Mail.class).sendMyself()).isSameAs(Thread.currentThread());
        }
    }

    static class Saving {
        @Transactional
        public boolean save() {
            return TransactionSynchronizationManager.isActualTransactionActive();
        }
    }

    static class Placing {
        private final Saving saving;

        Placing(Saving saving) {
            this.saving = saving;
        }

        public boolean place() {
            return saving.save();
        }
    }

    @Test
    void aMethodMovedToAnotherBeanIsCalledThroughItsProxy() {
        try (var app = TheCallThatSkipsTheTransactionTest.start(Saving.class, Placing.class)) {
            assertThat(app.getBean(Placing.class).place()).isTrue();
        }
    }
}
