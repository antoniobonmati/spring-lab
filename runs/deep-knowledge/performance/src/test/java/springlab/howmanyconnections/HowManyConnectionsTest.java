package springlab.howmanyconnections;

import static org.assertj.core.api.Assertions.assertThat;

import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.Recording;
import springlab.testing.Database;
import springlab.testing.OtherService;

/**
 * Two requests for a quote wait for a courier that does not answer until the test lets it. Then a
 * third request, for the stock, needs one query.
 */
class HowManyConnectionsTest {

    /**
     * The pool while both quotes wait: its size, how many connections they hold, whether the stock
     * was answered before the courier was, and how many requests were then waiting for a
     * connection.
     */
    record Run(int size, int held, boolean stockAnsweredFirst, int waiting) {}

    private static final String OFF = "spring.jpa.open-in-view=false";

    @Test
    void recordsWhoHoldsThePool() throws Exception {
        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("openInView", run(ReadThenAsk.class));
        runs.put("closed", run(ReadThenAsk.class, "--" + OFF));
        runs.put("inside", run(AskInTransaction.class, "--" + OFF));

        assertThat(runs.get("openInView")).isEqualTo(new Run(2, 2, false, 1));
        assertThat(runs.get("closed")).isEqualTo(new Run(2, 0, true, 0));
        assertThat(runs.get("inside")).isEqualTo(new Run(2, 2, false, 1));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("readThenAsk", Recording.source(ReadThenAsk.class));
        recording.put("askInTransaction", Recording.source(AskInTransaction.class));
        recording.put("catalog", Recording.source(Catalog.class));
        recording.put("courier", Recording.source(Courier.class));
        recording.put("controller", Recording.source(ShopController.class));
        recording.put("quotes", Recording.source(Quotes.class));
        recording.put("product", Recording.source(Product.class));
        recording.put("repository", Recording.source(ProductRepository.class));
        String pool = Files.readString(Path.of("src/main/resources/pool.properties")).strip();
        recording.put("properties", pool);
        recording.put("offProperties", pool + "\n" + OFF);
        recording.put("buildProperties",
                Files.readString(Path.of("src/main/resources/one-connection.properties")).strip());
        Recording.save("how-many-connections", recording);
    }

    static ConfigurableApplicationContext start(
            OtherService courier, SpringApplicationBuilder app, String... more) {
        var settings = new ArrayList<>(List.of(
                "--spring.config.additional-location=classpath:pool.properties",
                "--spring.sql.init.mode=always",
                "--spring.sql.init.schema-locations=classpath:products-schema.sql",
                "--courier.url=" + courier.url()));
        settings.addAll(List.of(more));
        return app.run(Database.empty().settings(settings.toArray(String[]::new)));
    }

    static HikariDataSource dataSource(ConfigurableApplicationContext app) {
        return (HikariDataSource) app.getBean(DataSource.class);
    }

    static CompletableFuture<Integer> get(ConfigurableApplicationContext app, String path) {
        var port = app.getEnvironment().getProperty("local.server.port");
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).build();
        var client = HttpClient.newHttpClient();
        return client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(HttpResponse::statusCode)
                .whenComplete((status, failure) -> client.shutdown());
    }

    static void await(BooleanSupplier condition) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        while (!condition.getAsBoolean()) {
            assertThat(System.nanoTime()).as("waited too long").isLessThan(deadline);
            Thread.onSpinWait();
        }
    }

    static Run run(Class<? extends Quotes> quotes, String... more) {
        var arrived = new CountDownLatch(2);
        var release = new CountDownLatch(1);
        try (var courier = new OtherService((path, body) -> {
                    arrived.countDown();
                    hold(release);
                    return new OtherService.Reply(200, "2");
                });
                var app = start(
                        courier,
                        new SpringApplicationBuilder(App.class)
                                .sources(ShopController.class, Catalog.class, Courier.class, quotes),
                        more)) {
            var requests = new ArrayList<CompletableFuture<Integer>>();
            int size = dataSource(app).getMaximumPoolSize();
            // With a pool of one, one quote is all that can be let in.
            int quotesAsked = Math.min(size, 2);
            for (var item : List.of("coffee", "tea").subList(0, quotesAsked)) {
                requests.add(get(app, "/quotes/" + item));
            }
            await(() -> arrived.getCount() == 2 - quotesAsked);
            HikariPoolMXBean pool = dataSource(app).getHikariPoolMXBean();
            int held = pool.getActiveConnections();

            var stock = get(app, "/stock/coffee");
            // With every connection held it can only wait; otherwise it gets one and is answered.
            if (held == size) {
                await(() -> pool.getThreadsAwaitingConnection() == 1);
            } else {
                await(stock::isDone);
            }
            var run = new Run(size, held, stock.isDone(), pool.getThreadsAwaitingConnection());

            release.countDown();
            requests.add(stock);
            requests.forEach(request -> assertThat(request.join()).isEqualTo(200));
            return run;
        }
    }

    static void hold(CountDownLatch release) {
        try {
            release.await(30, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
