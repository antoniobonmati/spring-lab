package springlab.remembertheanswer;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.transaction.TransactionExecution;
import org.springframework.transaction.TransactionExecutionListener;
import springlab.Recording;
import springlab.testing.Database;
import springlab.testing.JdbcWatch;

/** A customer asks for a price while the sale that changes it has not committed yet. */
class RememberTheAnswerTest {

    /**
     * One moment of the run: what happened, what a customer was told (0 when nobody asked), what
     * the cache holds then (0 when it has nothing) and what is committed in the table.
     */
    record Step(String who, String what, int answer, int queries, int cache, int table) {}

    record Run(String cacheManager, List<Step> steps) {}

    @Test
    void recordsEvictionBeforeAndAfterTheCommit() throws Exception {
        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("atOnce", run());
        runs.put("afterCommit", run(EvictAfterCommit.class));

        assertThat(last(runs.get("atOnce"))).extracting(Step::answer, Step::cache, Step::table)
                .containsExactly(10, 10, 8);
        assertThat(last(runs.get("afterCommit"))).extracting(Step::answer, Step::cache, Step::table)
                .containsExactly(8, 8, 8);
        // change() emptied the cache at once, or left it for the commit to empty.
        assertThat(runs.get("atOnce").steps().get(1).cache()).isZero();
        assertThat(runs.get("afterCommit").steps().get(1).cache()).isEqualTo(10);
        // So the customer in between went to the database, or did not.
        assertThat(runs.get("atOnce").steps().get(2).queries()).isOne();
        assertThat(runs.get("afterCommit").steps().get(2).queries()).isZero();
        assertThat(runs.get("atOnce").cacheManager()).isEqualTo("ConcurrentMapCacheManager");

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("prices", Recording.source(Prices.class));
        recording.put("sale", Recording.source(Sale.class));
        recording.put("afterCommit", Recording.source(EvictAfterCommit.class));
        recording.put("app", Recording.source(App.class));
        recording.put("runner", Recording.source(PriceRunner.class));
        Recording.save("remember-the-answer", recording);
    }

    private static Step last(Run run) {
        return run.steps().getLast();
    }

    static ConfigurableApplicationContext start(Database database, Class<?>... classes) {
        return new SpringApplicationBuilder(App.class)
                .sources(classes)
                .run(database.settings(
                        "--spring.sql.init.mode=always",
                        "--spring.sql.init.schema-locations=classpath:price-schema.sql"));
    }

    /** Holds a transaction just before its commit, until the test lets it go on. */
    static class Pause implements TransactionExecutionListener {

        final CountDownLatch reached = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);

        @Override
        public void beforeCommit(TransactionExecution transaction) {
            reached.countDown();
            await(release);
        }
    }

    static void await(CountDownLatch latch) {
        try {
            if (!latch.await(20, TimeUnit.SECONDS)) throw new IllegalStateException("never released");
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Run run(Class<?>... more) {
        Database database = Database.empty();
        List<String> queries = new ArrayList<>();
        Pause pause = new Pause();
        var classes = new ArrayList<Class<?>>(List.of(Prices.class, Sale.class));
        classes.addAll(List.of(more));
        try (var app = new SpringApplicationBuilder(App.class)
                .sources(classes.toArray(Class<?>[]::new))
                .initializers(context -> {
                    context.getBeanFactory().registerSingleton("watch", new JdbcWatch(call -> {
                        if (call.sql().startsWith("select")) queries.add(call.sql());
                    }));
                    context.getBeanFactory().registerSingleton("pause", pause);
                })
                .run(database.settings(
                        "--spring.sql.init.mode=always",
                        "--spring.sql.init.schema-locations=classpath:price-schema.sql"))) {
            Prices prices = app.getBean(Prices.class);
            CacheManager manager = app.getBean(CacheManager.class);
            Cache cache = manager.getCache("prices");
            List<Step> steps = new ArrayList<>();

            prices.price("coffee"); // somebody asked earlier: the price is cached
            queries.clear();
            steps.add(step("shop", "cached", 0, queries, cache, database));

            var sale = CompletableFuture.runAsync(app.getBean(Sale.class)::start);
            await(pause.reached);
            steps.add(step("sale", "changed", 0, queries, cache, database));
            steps.add(step("customer", "asked", prices.price("coffee"), queries, cache, database));

            pause.release.countDown();
            sale.join();
            steps.add(step("sale", "committed", 0, queries, cache, database));
            steps.add(step("customer", "asked", prices.price("coffee"), queries, cache, database));
            return new Run(manager.getClass().getSimpleName(), steps);
        }
    }

    private static Step step(
            String who, String what, int answer, List<String> queries, Cache cache, Database database) {
        int sent = queries.size();
        queries.clear();
        Integer cached = cache.get("coffee", Integer.class);
        int table = database.sql().sql("select amount from price").query(Integer.class).single();
        return new Step(who, what, answer, sent, cached == null ? 0 : cached, table);
    }
}
