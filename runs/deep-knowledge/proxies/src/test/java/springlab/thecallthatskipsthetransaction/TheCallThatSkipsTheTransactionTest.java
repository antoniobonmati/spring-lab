package springlab.thecallthatskipsthetransaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import springlab.Recording;

/** Places an order that fails, and records what Spring itself logged about transactions and SQL. */
class TheCallThatSkipsTheTransactionTest {

    record Run(List<String> log, int orders, int audit) {}

    @Test
    void recordsWhatIsLeft() throws Exception {
        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("direct", run(springlab.thecallthatskipsthetransaction.direct.OrderService.class,
                service -> service.place("coffee")));
        runs.put("self", run(springlab.thecallthatskipsthetransaction.self.OrderService.class,
                service -> service.place("coffee")));

        // The same two methods and annotations: only what audit() is called on differs.
        assertThat(runs.get("direct").orders()).isZero();
        assertThat(runs.get("direct").audit()).isZero();
        assertThat(runs.get("direct").log()).noneMatch(line -> line.contains("Suspending"));
        assertThat(runs.get("self").orders()).isZero();
        assertThat(runs.get("self").audit()).isEqualTo(1);
        assertThat(runs.get("self").log()).filteredOn(line -> line.contains("Suspending")).hasSize(1);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("direct", Recording.source(springlab.thecallthatskipsthetransaction.direct.OrderService.class));
        recording.put("self", Recording.source(springlab.thecallthatskipsthetransaction.self.OrderService.class));
        recording.put("runner", Recording.source(springlab.thecallthatskipsthetransaction.self.OrderRunner.class));
        recording.put("schema", Files.readString(Path.of("src/main/resources/orders-schema.sql")).strip());
        Recording.save("the-call-that-skips-the-transaction", recording);
    }

    static <T> Run run(Class<T> type, Consumer<T> place) {
        try (var app = start(type)) {
            var log = watch();
            assertThatThrownBy(() -> place.accept(app.getBean(type))).hasMessage("payment refused");
            List<String> lines = read(log, type.getPackageName() + ".");
            return new Run(lines, count(app, "orders"), count(app, "audit"));
        }
    }

    static final String SCHEMA = "spring.sql.init.schema-locations=classpath:orders-schema.sql";

    static ConfigurableApplicationContext start(Class<?>... classes) {
        return new SpringApplicationBuilder(App.class)
                .sources(classes)
                .properties(SCHEMA)
                .run();
    }

    static int count(ConfigurableApplicationContext app, String table) {
        return app.getBean(JdbcClient.class)
                .sql("select count(*) from " + table)
                .query(Integer.class)
                .single();
    }

    /** From now on, keeps what Spring logs at debug level about statements and transactions. */
    private static ListAppender<ILoggingEvent> watch() {
        var appender = new ListAppender<ILoggingEvent>();
        appender.start();
        for (String name : List.of(
                "org.springframework.jdbc.core.JdbcTemplate",
                "org.springframework.jdbc.support.JdbcTransactionManager")) {
            var logger = (Logger) LoggerFactory.getLogger(name);
            logger.setLevel(Level.DEBUG);
            logger.addAppender(appender);
        }
        return appender;
    }

    /** The lines that say what happened; the others name connection objects, different in each run. */
    private static List<String> read(ListAppender<ILoggingEvent> appender, String packageName) {
        return appender.list.stream()
                .map(ILoggingEvent::getFormattedMessage)
                .filter(line -> line.startsWith("Creating new transaction")
                        || line.startsWith("Participating")
                        || line.startsWith("Suspending")
                        || line.startsWith("Resuming")
                        || line.startsWith("Initiating")
                        || line.startsWith("Executing prepared SQL statement"))
                .map(line -> line.replace(packageName, ""))
                .toList();
    }
}
