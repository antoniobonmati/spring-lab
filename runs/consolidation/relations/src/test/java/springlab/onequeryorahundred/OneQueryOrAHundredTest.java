package springlab.onequeryorahundred;

import static org.assertj.core.api.Assertions.assertThat;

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
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.Recording;
import springlab.relations.Database;
import springlab.relations.SqlLog;

/** Lists a hundred orders in four ways, and records the SQL each one sent. */
class OneQueryOrAHundredTest {

    /** One SQL statement and how many times in a row it ran. */
    record Statement(String sql, int times) {}

    record Run(int queries, List<Statement> statements) {}

    static final String V1 = "onequeryorahundred/v1";
    private static final String BATCH =
            "spring.jpa.properties.hibernate.default_batch_fetch_size=100";

    /** The answer each run gave, which must not depend on how the orders were loaded. */
    private final List<String> answers = new ArrayList<>();

    @Test
    void recordsTheSameListLoadedInFourWays() throws Exception {
        Run lazy = run(Database.empty().settings(V1),
                springlab.onequeryorahundred.lazy.LazyApp.class,
                springlab.onequeryorahundred.lazy.FindAll.class);
        Run eager = run(Database.empty().settings(V1),
                springlab.onequeryorahundred.eager.EagerApp.class,
                springlab.onequeryorahundred.eager.FindAll.class);
        Run batch = run(Database.empty().settings(V1, "--" + BATCH),
                springlab.onequeryorahundred.lazy.LazyApp.class,
                springlab.onequeryorahundred.lazy.FindAll.class);
        Run join = run(Database.empty().settings(V1),
                springlab.onequeryorahundred.lazy.LazyApp.class,
                springlab.onequeryorahundred.lazy.JoinFetch.class);

        assertThat(lazy.queries()).isEqualTo(101);
        assertThat(lazy.statements()).extracting(Statement::times).containsExactly(1, 100);
        // Eager changes when the customers are loaded, not how many queries it takes.
        assertThat(eager).isEqualTo(lazy);
        assertThat(batch.queries()).isEqualTo(2);
        assertThat(join.queries()).isEqualTo(1);
        assertThat(join.statements().getFirst().sql()).contains("join customer");
        assertThat(answers).hasSize(4).containsOnly(answers.getFirst());
        assertThat(answers.getFirst())
                .startsWith("[{\"id\":1,\"customer\":\"Customer 1\"},")
                .endsWith("{\"id\":100,\"customer\":\"Customer 100\"}]");

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("lazy", lazy);
        runs.put("eager", eager);
        runs.put("batch", batch);
        runs.put("join", join);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("orders", 100);
        recording.put("runs", runs);
        recording.put("lazyOrder",
                Recording.source(springlab.onequeryorahundred.lazy.Order.class));
        recording.put("eagerOrder",
                Recording.source(springlab.onequeryorahundred.eager.Order.class));
        recording.put("findAll",
                Recording.source(springlab.onequeryorahundred.lazy.FindAll.class));
        recording.put("joinFetch",
                Recording.source(springlab.onequeryorahundred.lazy.JoinFetch.class));
        recording.put("repository",
                Recording.source(springlab.onequeryorahundred.lazy.OrderRepository.class));
        recording.put("batch", BATCH);
        recording.put("migration", Files.readString(Path.of(
                        "src/main/resources/db/onequeryorahundred/buildit/V1__create_books.sql"))
                .strip());
        recording.put("book",
                Recording.source(springlab.onequeryorahundred.buildit.Book.class));
        recording.put("bookRepository",
                Recording.source(springlab.onequeryorahundred.buildit.BookRepository.class));
        recording.put("bookController",
                Recording.source(springlab.onequeryorahundred.buildit.BookController.class));
        Recording.save("one-query-or-a-hundred", recording);
    }

    private Run run(String[] settings, Class<?> application, Class<?> list) throws Exception {
        try (var app = new SpringApplicationBuilder(application, list, OrderController.class)
                        .run(settings);
                var http = HttpClient.newHttpClient()) {
            SqlLog.clear();
            var response = http.send(
                    HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                                    + app.getEnvironment().getProperty("local.server.port")
                                    + "/orders"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).isEqualTo(200);
            answers.add(response.body());
            return count(SqlLog.statements());
        }
    }

    static Run count(List<String> sent) {
        List<Statement> statements = new ArrayList<>();
        for (String sql : sent) {
            if (!statements.isEmpty() && statements.getLast().sql().equals(sql)) {
                statements.set(statements.size() - 1,
                        new Statement(sql, statements.getLast().times() + 1));
            } else {
                statements.add(new Statement(sql, 1));
            }
        }
        return new Run(sent.size(), statements);
    }
}
