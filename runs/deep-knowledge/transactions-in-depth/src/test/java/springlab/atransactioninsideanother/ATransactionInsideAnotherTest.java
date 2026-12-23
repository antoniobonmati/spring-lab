package springlab.atransactioninsideanother;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.TransactionException;
import springlab.Recording;
import springlab.testing.Database;

/** Places an order whose points fail, with four kinds of add(), and records what Spring logged. */
class ATransactionInsideAnotherTest {

    /** What was logged, the exception that reached the caller ("" if none) and the rows left. */
    record Run(List<String> log, String thrown, int orders, int points) {}

    @Test
    void recordsFourKindsOfAdd() throws Exception {
        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("plain", run(PlainPoints.class));
        runs.put("required", run(RequiredPoints.class));
        runs.put("requiresNew", run(RequiresNewPoints.class));
        runs.put("nested", run(NestedPoints.class));

        assertThat(runs.get("plain")).extracting(Run::thrown, Run::orders, Run::points).containsExactly("", 1, 1);
        assertThat(runs.get("required")).extracting(Run::thrown, Run::orders, Run::points)
                .containsExactly("UnexpectedRollbackException", 0, 0);
        assertThat(runs.get("requiresNew")).extracting(Run::thrown, Run::orders, Run::points).containsExactly("", 1, 0);
        assertThat(runs.get("nested")).extracting(Run::thrown, Run::orders, Run::points).containsExactly("", 1, 0);

        // The catch block ran every time.
        runs.values().forEach(run -> assertThat(run.log()).contains("no points this time: points are down"));
        assertThat(runs.get("required").log())
                .containsSubsequence(
                        "Participating in existing transaction",
                        "Participating transaction failed - marking existing transaction as rollback-only",
                        "no points this time: points are down",
                        "Global transaction is marked as rollback-only but transactional code requested commit",
                        "Initiating transaction rollback");
        assertThat(connections(runs.get("requiresNew"))).isEqualTo(2);
        assertThat(connections(runs.get("nested"))).isEqualTo(1);
        assertThat(runs.get("nested").log()).anyMatch(line -> line.startsWith("Rolling back transaction to savepoint"));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("orders", Recording.source(Orders.class));
        recording.put("plain", Recording.source(PlainPoints.class));
        recording.put("required", Recording.source(RequiredPoints.class));
        recording.put("requiresNew", Recording.source(RequiresNewPoints.class));
        recording.put("nested", Recording.source(NestedPoints.class));
        recording.put("points", Recording.source(Points.class));
        recording.put("runner", Recording.source(OrderRunner.class));
        recording.put("schema", Files.readString(Path.of("src/main/resources/points-schema.sql")).strip());
        Recording.save("a-transaction-inside-another", recording);
    }

    private static long connections(Run run) {
        return run.log().stream().filter(line -> line.startsWith("Acquired Connection")).count();
    }

    static ConfigurableApplicationContext start(Class<?> app, Database database, Class<?>[] classes, String... more) {
        var settings = new ArrayList<>(List.of(
                "--spring.sql.init.mode=always", "--spring.sql.init.schema-locations=classpath:points-schema.sql"));
        settings.addAll(List.of(more));
        return new SpringApplicationBuilder(app).sources(classes).run(database.settings(settings.toArray(String[]::new)));
    }

    static int count(Database database, String table) {
        return database.sql().sql("select count(*) from " + table).query(Integer.class).single();
    }

    private static Run run(Class<? extends Points> points) {
        Database database = Database.empty();
        try (var app = start(App.class, database, new Class<?>[] {Orders.class, points})) {
            var log = watch();
            String thrown = "";
            try {
                app.getBean(Orders.class).place("coffee");
            } catch (TransactionException failure) {
                thrown = failure.getClass().getSimpleName();
            }
            return new Run(read(log), thrown, count(database, "orders"), count(database, "points"));
        }
    }

    /** From now on, keeps what Spring logs about statements and transactions, and the catch block. */
    private static ListAppender<ILoggingEvent> watch() {
        var appender = new ListAppender<ILoggingEvent>();
        appender.start();
        for (Class<?> type : List.of(JdbcTemplate.class, JdbcTransactionManager.class, Orders.class)) {
            var logger = (Logger) LoggerFactory.getLogger(type);
            logger.setLevel(Level.DEBUG);
            logger.addAppender(appender);
        }
        return appender;
    }

    /** The lines that say what happened, without the names of connection objects, new in each run. */
    private static List<String> read(ListAppender<ILoggingEvent> appender) {
        List<String> wanted = List.of(
                "Creating new transaction", "Creating nested transaction", "Acquired Connection",
                "Participating", "Setting JDBC transaction", "Suspending", "Resuming", "Initiating",
                "Global transaction", "Rolling back transaction to savepoint", "Releasing transaction savepoint",
                "Executing prepared SQL statement", "no points");
        return appender.list.stream()
                .map(ILoggingEvent::getFormattedMessage)
                .filter(line -> wanted.stream().anyMatch(line::startsWith))
                .map(line -> line.replaceAll(" \\[Hikari[^\\]]*\\]", "")
                        .replace(Orders.class.getPackageName() + ".", ""))
                .toList();
    }
}
