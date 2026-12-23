package springlab.whatcananothertransactionsee;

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
import java.util.regex.Pattern;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.JdbcTransactionManager;
import springlab.Recording;
import springlab.testing.Database;

/** Reads a price twice at three isolation levels while somebody else changes it at three moments. */
class WhatCanAnotherTransactionSeeTest {

    /** One thing that happened, and whose transaction did it: "you" or "other". */
    record Step(String who, String text) {}

    record Run(Reads reads, List<Step> steps, int stored) {}

    /** When the other transaction writes, and whether it has committed before your next read. */
    enum Moment {
        BEFORE_FIRST_READ,
        BETWEEN_READS,
        NOT_COMMITTED
    }

    @Test
    void recordsNineRuns() throws Exception {
        Map<String, Class<? extends PriceReading>> levels = new LinkedHashMap<>();
        levels.put("readUncommitted", ReadUncommitted.class);
        levels.put("byDefault", ByDefault.class);
        levels.put("repeatableRead", RepeatableRead.class);

        Map<String, Map<Moment, Run>> runs = new LinkedHashMap<>();
        levels.forEach((name, level) -> {
            Map<Moment, Run> byMoment = new LinkedHashMap<>();
            for (Moment moment : Moment.values()) {
                byMoment.put(moment, run(level, moment));
            }
            runs.put(name, byMoment);
        });

        runs.forEach((level, byMoment) -> {
            // Committed before your first query: every level reads it.
            assertThat(byMoment.get(Moment.BEFORE_FIRST_READ).reads()).isEqualTo(new Reads(12, 12));
            // Not committed: no level reads it, READ_UNCOMMITTED included.
            assertThat(byMoment.get(Moment.NOT_COMMITTED).reads()).isEqualTo(new Reads(10, 10));
            byMoment.values().forEach(run -> assertThat(run.stored()).isEqualTo(12));
        });
        assertThat(runs.get("readUncommitted").get(Moment.BETWEEN_READS).reads()).isEqualTo(new Reads(10, 12));
        assertThat(runs.get("byDefault").get(Moment.BETWEEN_READS).reads()).isEqualTo(new Reads(10, 12));
        assertThat(runs.get("repeatableRead").get(Moment.BETWEEN_READS).reads()).isEqualTo(new Reads(10, 10));
        assertThat(runs.get("repeatableRead").get(Moment.BEFORE_FIRST_READ).steps())
                .containsExactly(
                        new Step("you", "begin, ISOLATION_REPEATABLE_READ"),
                        new Step("other", "update product set price = 12 where id = 1"),
                        new Step("other", "commit"),
                        new Step("you", "select price from product where id = 1"),
                        new Step("you", "select price from product where id = 1"),
                        new Step("you", "commit"));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("readUncommitted", Recording.source(ReadUncommitted.class));
        recording.put("byDefault", Recording.source(ByDefault.class));
        recording.put("repeatableRead", Recording.source(RepeatableRead.class));
        recording.put("other", Recording.source(SomebodyElse.class));
        recording.put("schema", Files.readString(Path.of("src/main/resources/sales-schema.sql")).strip());
        recording.put("report", Recording.source(springlab.whatcananothertransactionsee.buildit.SalesReport.class));
        recording.put("till", Recording.source(springlab.whatcananothertransactionsee.buildit.Till.class));
        recording.put("runner", Recording.source(springlab.whatcananothertransactionsee.buildit.ReportRunner.class));
        Recording.save("what-can-another-transaction-see", recording);
    }

    static ConfigurableApplicationContext start(Database database, Class<?>... classes) {
        return new SpringApplicationBuilder(App.class)
                .sources(classes)
                .run(database.settings(
                        "--spring.sql.init.mode=always", "--spring.sql.init.schema-locations=classpath:price-schema.sql"));
    }

    static int stored(Database database) {
        return database.sql().sql("select price from product where id = 1").query(Integer.class).single();
    }

    private static Run run(Class<? extends PriceReading> level, Moment moment) {
        Database database = Database.empty();
        try (var app = start(database, level)) {
            List<Step> steps = new ArrayList<>();
            var log = watch(steps);
            try (var other = new SomebodyElse(app.getBean(DataSource.class))) {
                Runnable writes = () -> {
                    other.changesThePrice();
                    steps.add(new Step("other", "update product set price = 12 where id = 1"));
                };
                Runnable commits = () -> {
                    other.commits();
                    steps.add(new Step("other", "commit"));
                };
                Runnable both = () -> {
                    writes.run();
                    commits.run();
                };
                Runnable nothing = () -> {};
                Reads reads = app.getBean(PriceReading.class).twice(
                        moment == Moment.BEFORE_FIRST_READ ? both : nothing,
                        switch (moment) {
                            case BEFORE_FIRST_READ -> nothing;
                            case BETWEEN_READS -> both;
                            case NOT_COMMITTED -> writes;
                        });
                if (moment == Moment.NOT_COMMITTED) commits.run();
                unwatch(log); // the look at the table afterwards is not a step
                return new Run(reads, steps, stored(database));
            }
        }
    }

    private static final List<Class<?>> LOGGED = List.of(JdbcTemplate.class, JdbcTransactionManager.class);
    private static final Pattern BEGIN = Pattern.compile("Creating new transaction .*,(ISOLATION_\\w+).*");

    /** Adds your side to the steps, from what Spring logs, in the order it happens. */
    private static ListAppender<ILoggingEvent> watch(List<Step> steps) {
        var appender = new ListAppender<ILoggingEvent>() {
            @Override
            protected void append(ILoggingEvent event) {
                String line = event.getFormattedMessage();
                var begin = BEGIN.matcher(line);
                if (begin.matches()) steps.add(new Step("you", "begin, " + begin.group(1)));
                if (line.startsWith("Executing prepared SQL statement")) {
                    steps.add(new Step("you", line.substring(line.indexOf('[') + 1, line.length() - 1)));
                }
                if (line.equals("Initiating transaction commit")) steps.add(new Step("you", "commit"));
            }
        };
        appender.start();
        for (Class<?> type : LOGGED) {
            var logger = (Logger) LoggerFactory.getLogger(type);
            logger.setLevel(Level.DEBUG);
            logger.addAppender(appender);
        }
        return appender;
    }

    private static void unwatch(ListAppender<ILoggingEvent> appender) {
        LOGGED.forEach(type -> ((Logger) LoggerFactory.getLogger(type)).detachAppender(appender));
    }
}
