package springlab.remembertheanswer;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.transaction.support.TransactionTemplate;
import springlab.testing.Database;
import springlab.testing.JdbcWatch;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    static class Products {
        int calls;

        @Cacheable("products")
        public int price(String item) {
            return 10;
        }

        @Cacheable("products")
        public int stock(String item) {
            return 500;
        }

        @Cacheable("toppings")
        public List<String> toppings() {
            return new ArrayList<>(List.of("milk"));
        }

        @Cacheable("notes")
        public String note(String item) {
            calls++;
            return null;
        }

        /** A field read on the proxy is not the field of your object, so it is asked for. */
        int calls() {
            return calls;
        }
    }

    private static ConfigurableApplicationContext start(Class<?>... classes) {
        return RememberTheAnswerTest.start(Database.empty(), classes);
    }

    @Test
    void theKeyIsOnlyTheArgumentsNeverTheMethod() {
        try (var app = start(Products.class)) {
            var products = app.getBean(Products.class);
            assertThat(products.price("coffee")).isEqualTo(10);
            assertThat(products.stock("coffee")).isEqualTo(10);
        }
    }

    @Test
    void theDefaultCacheGivesBackTheVeryObjectItWasGiven() {
        try (var app = start(Products.class)) {
            var products = app.getBean(Products.class);
            products.toppings().add("sugar");
            assertThat(products.toppings()).containsExactly("milk", "sugar");
        }
    }

    @Test
    void aNullAnswerIsCachedToo() {
        try (var app = start(Products.class)) {
            var products = app.getBean(Products.class);
            products.note("coffee");
            products.note("coffee");
            assertThat(products.calls()).isOne();
        }
    }

    @Test
    void evictingAtTheCommitLeavesTheOldPriceForTheSameTransactionToo() {
        try (var app = start(Prices.class, EvictAfterCommit.class)) {
            var prices = app.getBean(Prices.class);
            prices.price("coffee");

            app.getBean(TransactionTemplate.class).executeWithoutResult(status -> {
                prices.change("coffee", 8);
                assertThat(prices.price("coffee")).isEqualTo(10);
            });

            assertThat(prices.price("coffee")).isEqualTo(8);
        }
    }

    @Test
    void aReaderThatReadBeforeTheCommitCanStillCacheTheOldPrice() {
        var read = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var reader = new Thread[1];
        Database database = Database.empty();
        try (var app = new SpringApplicationBuilder(App.class)
                .sources(Prices.class, Sale.class, EvictAfterCommit.class)
                .initializers(context -> context.getBeanFactory().registerSingleton("watch", new JdbcWatch(call -> {
                    // The reader has its row from the database, and has not yet cached it.
                    if (call.sql().startsWith("select") && Thread.currentThread() == reader[0]) {
                        read.countDown();
                        RememberTheAnswerTest.await(release);
                    }
                })))
                .run(database.settings(
                        "--spring.sql.init.mode=always",
                        "--spring.sql.init.schema-locations=classpath:price-schema.sql"))) {
            var prices = app.getBean(Prices.class);
            var answer = new CompletableFuture<Integer>();
            reader[0] = new Thread(() -> answer.complete(prices.price("coffee")));
            reader[0].start();
            RememberTheAnswerTest.await(read);

            app.getBean(Sale.class).start(); // commits, and evicts nothing: nothing is cached yet
            release.countDown();

            assertThat(answer.join()).isEqualTo(10);
            assertThat(prices.price("coffee")).isEqualTo(10);
        }
    }
}
