package springlab.followonerequest;

import static org.assertj.core.api.Assertions.assertThat;

import brave.handler.MutableSpan;
import brave.handler.SpanHandler;
import brave.propagation.TraceContext;
import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.Recording;
import springlab.followonerequest.shop.BuilderStock;
import springlab.followonerequest.shop.CreateStock;
import springlab.followonerequest.shop.OfferController;
import springlab.followonerequest.shop.ShopApp;
import springlab.followonerequest.shop.Stock;
import springlab.followonerequest.shop.ThreadStock;
import springlab.followonerequest.stock.StockApp;
import springlab.followonerequest.stock.StockController;

/**
 * One request to the shop, which asks the stock service, another application. Trace ids are made
 * anew on each run, so the recording names them "trace A", "trace B".
 */
class FollowOneRequestTest {

    /** A span of a trace; depth is how far it is below the first one of its trace. */
    record Span(String trace, int depth, String service, String kind, String name) {}

    /** What the two services recorded, and the trace the stock service was told of, or "none". */
    record Run(List<Span> spans, String header) {}

    record Ended(String service, String trace, String id, String parent, String kind, String name) {}

    static class Collector extends SpanHandler {

        final List<Ended> spans = new CopyOnWriteArrayList<>();
        private final String service;
        private final List<Ended> shared;

        Collector(String service, List<Ended> shared) {
            this.service = service;
            this.shared = shared;
        }

        @Override
        public boolean end(TraceContext context, MutableSpan span, Cause cause) {
            shared.add(new Ended(
                    service,
                    context.traceIdString(),
                    context.spanIdString(),
                    context.parentIdString(),
                    span.kind() == null ? "" : span.kind().name().toLowerCase(),
                    span.name()));
            return true;
        }
    }

    @Test
    void recordsTheTracesOfThreeWaysToCall() throws Exception {
        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("builder", run(BuilderStock.class, 3));
        runs.put("create", run(CreateStock.class, 2));
        runs.put("thread", run(ThreadStock.class, 3));

        assertThat(traces(runs.get("builder"))).containsExactly("trace A");
        assertThat(traces(runs.get("create"))).containsExactly("trace A", "trace B");
        assertThat(traces(runs.get("thread"))).containsExactly("trace A", "trace B");
        assertThat(runs.get("builder").spans()).extracting(Span::depth).containsExactly(0, 1, 2);
        assertThat(runs.get("builder").header()).isEqualTo("trace A");
        assertThat(runs.get("create").header()).isEqualTo("none");
        assertThat(runs.get("thread").header()).isEqualTo("trace B");

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("controller", Recording.source(OfferController.class));
        recording.put("interface", Recording.source(Stock.class));
        recording.put("builder", Recording.source(BuilderStock.class));
        recording.put("create", Recording.source(CreateStock.class));
        recording.put("thread", Recording.source(ThreadStock.class));
        recording.put("stock", Recording.source(StockController.class));
        recording.put("carry", Files.readString(Path.of("src/main/resources/carry.properties")).strip());
        Recording.save("follow-one-request", recording);
    }

    private static List<String> traces(Run run) {
        return run.spans().stream().map(Span::trace).distinct().toList();
    }

    static String[] settings(String... more) {
        var settings = new ArrayList<>(List.of(
                "--server.address=127.0.0.1",
                "--server.port=0",
                // The module has JPA for other lessons; these two applications use no database.
                "--spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
                // By default only one request in ten is recorded.
                "--management.tracing.sampling.probability=1.0"));
        settings.addAll(Arrays.asList(more));
        // A later argument of the same name would be added to the first, not replace it.
        if (Arrays.stream(more).anyMatch(setting -> setting.startsWith("--server.port="))) {
            settings.remove("--server.port=0");
        }
        return settings.toArray(String[]::new);
    }

    static HttpResponse<String> get(int port, String path, String... headers) {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
        if (headers.length > 0) request.headers(headers);
        try (var client = HttpClient.newHttpClient()) {
            return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException | InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    static int port(ConfigurableApplicationContext app) {
        return Integer.parseInt(app.getEnvironment().getProperty("local.server.port"));
    }

    private static Run run(Class<? extends Stock> caller, int expected) {
        List<Ended> ended = new CopyOnWriteArrayList<>();
        List<String> headers = new CopyOnWriteArrayList<>();
        Filter remember = (request, response, chain) -> {
            headers.add(String.valueOf(((HttpServletRequest) request).getHeader("traceparent")));
            chain.doFilter(request, response);
        };
        try (var stock = new SpringApplicationBuilder(StockApp.class)
                        .sources(StockController.class)
                        .initializers(context -> {
                            context.getBeanFactory().registerSingleton("spans", new Collector("stock", ended));
                            context.getBeanFactory().registerSingleton("remember", remember);
                        })
                        .run(settings("--spring.application.name=stock"));
                var shop = new SpringApplicationBuilder(ShopApp.class)
                        .sources(OfferController.class, caller)
                        .initializers(context -> context.getBeanFactory()
                                .registerSingleton("spans", new Collector("shop", ended)))
                        .run(settings(
                                "--spring.application.name=shop",
                                "--stock.url=http://127.0.0.1:" + port(stock)))) {
            assertThat(get(port(shop), "/offer").body()).isEqualTo("3");
            // A server ends its span just after the answer has left.
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
            while (ended.size() < expected) {
                assertThat(System.nanoTime()).as("spans: " + ended).isLessThan(deadline);
                Thread.onSpinWait();
            }
            assertThat(ended).hasSize(expected);
            return describe(ended, headers.getFirst());
        }
    }

    /** Each trace as a tree, the request's own first. */
    private static Run describe(List<Ended> ended, String header) {
        var request = ended.stream()
                .filter(span -> span.service().equals("shop") && span.kind().equals("server"))
                .findFirst()
                .orElseThrow();
        Map<String, String> labels = new LinkedHashMap<>();
        labels.put(request.trace(), "trace A");
        for (var span : ended) {
            labels.computeIfAbsent(span.trace(), id -> "trace " + (char) ('A' + labels.size()));
        }
        List<Span> spans = new ArrayList<>();
        for (var trace : labels.keySet()) {
            var inTrace = ended.stream().filter(span -> span.trace().equals(trace)).toList();
            var ids = inTrace.stream().map(Ended::id).toList();
            for (var root : inTrace) {
                if (root.parent() == null || !ids.contains(root.parent())) {
                    add(spans, labels.get(trace), 0, root, inTrace);
                }
            }
        }
        String told = header.equals("null")
                ? "none"
                : labels.entrySet().stream()
                        .filter(label -> header.contains(label.getKey()))
                        .map(Map.Entry::getValue)
                        .findFirst()
                        .orElseThrow();
        return new Run(spans, told);
    }

    private static void add(List<Span> spans, String trace, int depth, Ended span, List<Ended> inTrace) {
        spans.add(new Span(trace, depth, span.service(), span.kind(), span.name()));
        inTrace.stream()
                .filter(child -> span.id().equals(child.parent()))
                .forEach(child -> add(spans, trace, depth + 1, child, inTrace));
    }
}
