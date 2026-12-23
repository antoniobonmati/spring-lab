package springlab.setalimitonwaiting;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import springlab.Recording;
import springlab.otherservices.Shop;

/**
 * Two customers ask about a product while the warehouse is silent, and a third opens a page that
 * never calls it. Records who is answered before the warehouse says anything, never how long it
 * took.
 */
class SetALimitOnWaitingTest {

    /** A status, and whether it came while the warehouse had still said nothing. */
    record Answer(int status, boolean whileSilent) {}

    /** What the two customers and the third one got, and whom the shop finished with first. */
    record Run(List<String> properties, Answer customers, Answer about, String first) {}

    /** The shop's Tomcat has 200 threads; with 2, two waiting customers are enough. */
    private static final String TWO_THREADS = "server.tomcat.threads.max=2";
    private static final String LIMIT = "spring.http.clients.read-timeout=1s";
    private static final String VIRTUAL = "spring.threads.virtual.enabled=true";

    /** Long enough for a shop that can answer to have answered. */
    private static final int PATIENCE_SECONDS = 3;

    @Test
    void recordsWhoIsAnsweredWhileTheWarehouseIsSilent() throws Exception {
        Run noLimit = run(List.of(TWO_THREADS));
        Run limit = run(List.of(TWO_THREADS, LIMIT));
        Run virtual = run(List.of(TWO_THREADS, VIRTUAL));

        assertThat(noLimit.customers()).isEqualTo(new Answer(200, false));
        assertThat(noLimit.about()).isEqualTo(new Answer(200, false));
        assertThat(noLimit.first()).isEqualTo("/products/1");
        assertThat(limit.customers()).isEqualTo(new Answer(503, true));
        assertThat(limit.about()).isEqualTo(new Answer(200, true));
        // /about got a thread only after a customer was given up on.
        assertThat(limit.first()).isEqualTo("/products/1");
        assertThat(virtual.customers()).isEqualTo(new Answer(200, false));
        assertThat(virtual.about()).isEqualTo(new Answer(200, true));
        assertThat(virtual.first()).isEqualTo("/about");

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("noLimit", noLimit);
        runs.put("limit", limit);
        runs.put("virtual", virtual);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("controller", Recording.source(ProductController.class));
        recording.put("properties", String.join("\n",
                LIMIT, "prices.url=http://localhost:8080"));
        recording.put("slowController", Recording.source(
                springlab.setalimitonwaiting.buildit.SlowPriceController.class));
        recording.put("bookController", Recording.source(
                springlab.setalimitonwaiting.buildit.BookController.class));
        Recording.save("set-a-limit-on-waiting", recording);
    }

    private static Run run(List<String> properties) throws Exception {
        try (var warehouse = new SlowWarehouse();
                var app = start(warehouse, properties);
                ExecutorService browsers = Executors.newVirtualThreadPerTaskExecutor()) {
            Answered.PATHS.clear();
            var first = get(browsers, app, "/products/1");
            var second = get(browsers, app, "/products/1");
            warehouse.awaitArrived(2);
            var about = get(browsers, app, "/about");

            boolean aboutEarly = answersSoon(about);
            boolean firstEarly = answersSoon(first);
            boolean secondEarly = answersSoon(second);
            warehouse.letGo();

            var one = new Answer(status(first), firstEarly);
            assertThat(new Answer(status(second), secondEarly)).isEqualTo(one);
            var third = new Answer(status(about), aboutEarly);
            return new Run(properties, one, third, Answered.PATHS.getFirst());
        }
    }

    private static org.springframework.context.ConfigurableApplicationContext start(
            SlowWarehouse warehouse, List<String> properties) {
        var settings = new java.util.ArrayList<>(properties);
        settings.add("warehouse.url=" + warehouse.url());
        return Shop.start(List.of(ShopApp.class, ProductController.class, Answered.class),
                settings.toArray(String[]::new));
    }

    private static CompletableFuture<HttpResponse<String>> get(ExecutorService browsers,
            org.springframework.context.ConfigurableApplicationContext app, String path) {
        return CompletableFuture.supplyAsync(() -> Shop.get(app, path), browsers);
    }

    private static boolean answersSoon(CompletableFuture<?> answer) throws Exception {
        try {
            answer.get(PATIENCE_SECONDS, TimeUnit.SECONDS);
            return true;
        } catch (TimeoutException stillWaiting) {
            return false;
        }
    }

    private static int status(CompletableFuture<HttpResponse<String>> answer) throws Exception {
        return answer.get(20, TimeUnit.SECONDS).statusCode();
    }
}
