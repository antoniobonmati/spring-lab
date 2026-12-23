package springlab.findwhatisslowfirst;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationHandler;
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
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.Recording;
import springlab.testing.Database;
import springlab.testing.JdbcWatch;
import springlab.testing.SqlLog;

/** Asks for the list of orders and notes which of the two timers was running for each query. */
class FindWhatIsSlowFirstTest {

    static final String REQUEST = "http.server.requests";
    static final String SERVICE = "orders.list";

    /**
     * A query, whether the timer on the service was running when it was sent, and whether it was
     * Jackson, writing the answer, that caused it.
     */
    record Query(String sql, boolean inService, boolean writingJson) {}

    record Run(int status, List<Query> queries) {}

    /** Writes each timer's start and end among the statements. */
    static class Timers implements ObservationHandler<Observation.Context> {

        final CountDownLatch answered = new CountDownLatch(1);

        @Override
        public void onStart(Observation.Context context) {
            SqlLog.add("start", context.getName());
        }

        @Override
        public void onStop(Observation.Context context) {
            SqlLog.add("stop", context.getName());
            if (context.getName().equals(REQUEST)) answered.countDown();
        }

        @Override
        public boolean supportsContext(Observation.Context context) {
            return true;
        }
    }

    @Test
    void recordsWhereTheQueriesRun() throws Exception {
        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("entities", run(EntityOrders.class));
        runs.put("records", run(LineOrders.class));

        runs.values().forEach(run -> {
            assertThat(run.status()).isEqualTo(200);
            assertThat(run.queries()).hasSize(6);
        });
        assertThat(runs.get("entities").queries()).filteredOn(Query::inService).hasSize(1);
        assertThat(runs.get("records").queries()).filteredOn(Query::inService).hasSize(6);
        assertThat(runs.get("entities").queries()).filteredOn(Query::writingJson).hasSize(5);
        assertThat(runs.get("records").queries()).noneMatch(Query::writingJson);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("entities", Recording.source(EntityOrders.class));
        recording.put("records", Recording.source(LineOrders.class));
        recording.put("controller", Recording.source(OrderController.class));
        recording.put("order", Recording.source(PurchaseOrder.class));
        recording.put("customer", Recording.source(Customer.class));
        recording.put("repository", Recording.source(PurchaseOrderRepository.class));
        recording.put("interface", Recording.source(Orders.class));
        recording.put("properties", Files.readString(Path.of("src/main/resources/observed.properties")).strip());
        Recording.save("find-what-is-slow-first", recording);
    }

    static ConfigurableApplicationContext start(Class<?> orders, String... more) {
        return start(new SpringApplicationBuilder(App.class).sources(OrderController.class, orders), more);
    }

    static ConfigurableApplicationContext start(SpringApplicationBuilder app, String... more) {
        var settings = new ArrayList<>(List.of(
                "--spring.config.additional-location=classpath:observed.properties",
                "--spring.sql.init.mode=always",
                "--spring.sql.init.schema-locations=classpath:orders-schema.sql"));
        settings.addAll(List.of(more));
        return app.run(Database.empty().settings(settings.toArray(String[]::new)));
    }

    static HttpResponse<String> get(ConfigurableApplicationContext app, String path) {
        var port = app.getEnvironment().getProperty("local.server.port");
        try (var client = HttpClient.newHttpClient()) {
            return client.send(
                    HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).build(),
                    HttpResponse.BodyHandlers.ofString());
        } catch (IOException | InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean calledByJackson() {
        return StackWalker.getInstance()
                .walk(frames -> frames.anyMatch(frame -> frame.getClassName().startsWith("tools.jackson.")));
    }

    private static Run run(Class<?> orders) throws InterruptedException {
        var timers = new Timers();
        List<Boolean> writingJson = new CopyOnWriteArrayList<>();
        var builder = new SpringApplicationBuilder(App.class)
                .sources(OrderController.class, orders)
                .initializers(context -> {
                    context.getBeanFactory().registerSingleton("timers", timers);
                    context.getBeanFactory().registerSingleton("watch", new JdbcWatch(call -> {
                        if (call.kind().equals("execute")) writingJson.add(calledByJackson());
                    }));
                });
        try (var app = start(builder)) {
            SqlLog.clear();
            writingJson.clear();
            var response = get(app, "/orders");
            assertThat(timers.answered.await(20, TimeUnit.SECONDS)).isTrue();
            List<Query> queries = new ArrayList<>();
            boolean inService = false;
            for (var event : SqlLog.events()) {
                if (event.text().equals(SERVICE)) inService = event.kind().equals("start");
                if (event.kind().equals("sql")) {
                    queries.add(new Query(event.text(), inService, writingJson.get(queries.size())));
                }
            }
            assertThat(SqlLog.events()).extracting(SqlLog.Event::text).contains(REQUEST, SERVICE);
            return new Run(response.statusCode(), queries);
        }
    }
}
