package springlab.threadsthatcostlittle;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import springlab.Recording;
import springlab.testing.Database;

/** 300 requests at once, waiting for a database or a service that does not answer yet. */
class ThreadsThatCostLittleTest {

    static final int REQUESTS = 300;

    /**
     * Where the requests are while nothing answers: at what they wait for, waiting for a database
     * connection, or waiting for a thread; and how one of their threads looks.
     */
    record Run(int atWork, int forConnection, int forThread, boolean virtual, String thread, int answered) {}

    @Test
    void recordsWhereThreeHundredRequestsWait() throws Exception {
        Map<String, Map<String, Run>> runs = new LinkedHashMap<>();
        for (String waitsFor : List.of("database", "service")) {
            Map<String, Run> byThreads = new LinkedHashMap<>();
            byThreads.put("virtual", run(waitsFor, true));
            byThreads.put("platform", run(waitsFor, false));
            runs.put(waitsFor, byThreads);
        }

        // Tomcat's 200 threads, then the 10 connections of the pool.
        assertThat(runs.get("service").get("platform")).extracting(Run::atWork, Run::forConnection, Run::forThread)
                .containsExactly(200, 0, 100);
        assertThat(runs.get("service").get("virtual")).extracting(Run::atWork, Run::forConnection, Run::forThread)
                .containsExactly(300, 0, 0);
        assertThat(runs.get("database").get("platform")).extracting(Run::atWork, Run::forConnection, Run::forThread)
                .containsExactly(10, 190, 100);
        assertThat(runs.get("database").get("virtual")).extracting(Run::atWork, Run::forConnection, Run::forThread)
                .containsExactly(10, 290, 0);
        runs.values().forEach(byThreads -> byThreads.forEach((threads, run) -> {
            assertThat(run.virtual()).isEqualTo(threads.equals("virtual"));
            assertThat(run.thread()).isEqualTo(threads.equals("virtual") ? "tomcat-handler-N" : "http-nio-…-exec-N");
            assertThat(run.answered()).isEqualTo(REQUESTS); // nobody is lost once the answer comes
        }));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("requests", REQUESTS);
        recording.put("runs", runs);
        recording.put("virtualThreads", BuildItTest.VIRTUAL_THREADS);
        recording.put("shop", Recording.source(Shop.class));
        recording.put("schema", Files.readString(Path.of("src/main/resources/orders-schema.sql")).strip());
        recording.put("whoAmI", Recording.source(springlab.threadsthatcostlittle.buildit.WhoAmI.class));
        Recording.save("threads-that-cost-little", recording);
    }

    private static Run run(String waitsFor, boolean virtual) throws Exception {
        Database database = Database.empty();
        try (var service = new SlowService();
                var app = Running.start(database, service.url(), "--spring.threads.virtual.enabled=" + virtual);
                var http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
                Connection lock = DriverManager.getConnection(
                        app.property("spring.datasource.url"),
                        app.property("spring.datasource.username"),
                        app.property("spring.datasource.password"))) {
            if (waitsFor.equals("database")) {
                // Every query of the table waits, inside the database, until this is committed.
                lock.setAutoCommit(false);
                lock.createStatement().execute("lock table orders in access exclusive mode");
            }
            var request = HttpRequest.newBuilder(app.uri(waitsFor.equals("database") ? "/orders" : "/price"))
                    .build();
            List<CompletableFuture<HttpResponse<String>>> answers = new ArrayList<>();
            for (int i = 0; i < REQUESTS; i++) {
                answers.add(http.sendAsync(request, HttpResponse.BodyHandlers.ofString()));
            }

            // No sleeps: each limit is reached, or the test never ends.
            boolean atDatabase = waitsFor.equals("database");
            int entering = virtual ? REQUESTS : 200;
            int atWork = atDatabase ? 10 : entering;
            var somebodyElse = database.sql();
            while (app.entered() < entering
                    || app.waitingForThread() < REQUESTS - entering
                    || (atDatabase ? app.waitingForConnection() < entering - atWork : service.waiting() < atWork)) {
                Thread.onSpinWait();
            }
            int queries = 0;
            while (atDatabase && queries < atWork) {
                queries = somebodyElse.sql("select count(*) from pg_locks where not granted")
                        .query(Integer.class)
                        .single();
            }
            var thread = app.thread();
            var seen = new int[] {
                atDatabase ? queries : service.waiting(), app.waitingForConnection(), app.waitingForThread()
            };

            if (atDatabase) lock.commit();
            service.answer();
            int answered = (int) answers.stream()
                    .map(CompletableFuture::join)
                    .filter(response -> response.statusCode() == 200)
                    .count();
            return new Run(
                    seen[0],
                    seen[1],
                    seen[2],
                    thread.isVirtual(),
                    thread.getName().replaceFirst("^http-nio-.*-exec-", "http-nio-…-exec-").replaceFirst("\\d+$", "N"),
                    answered);
        }
    }

    /** The other service: it takes a request and says nothing until told to. */
    static final class SlowService implements AutoCloseable {

        private final HttpServer server;
        private final AtomicInteger waiting = new AtomicInteger();
        private final CountDownLatch gate = new CountDownLatch(1);

        SlowService() throws IOException {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), REQUESTS);
            server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
            server.createContext("/price", exchange -> {
                waiting.incrementAndGet();
                try {
                    gate.await();
                } catch (InterruptedException failure) {
                    throw new IllegalStateException(failure);
                }
                exchange.sendResponseHeaders(200, 2);
                exchange.getResponseBody().write("42".getBytes());
                exchange.close();
            });
            server.start();
        }

        String url() {
            return "http://127.0.0.1:" + server.getAddress().getPort();
        }

        int waiting() {
            return waiting.get();
        }

        void answer() {
            gate.countDown();
        }

        @Override
        public void close() {
            answer();
            server.stop(0);
        }
    }
}
