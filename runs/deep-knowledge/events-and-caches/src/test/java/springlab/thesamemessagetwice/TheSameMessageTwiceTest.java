package springlab.thesamemessagetwice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.transaction.TransactionExecution;
import org.springframework.transaction.TransactionExecutionListener;
import springlab.Recording;
import springlab.testing.Database;
import springlab.testing.JdbcWatch;

/** Delivers one message, stops the consumer between its commit and the queue, and delivers again. */
class TheSameMessageTwiceTest {

    /** What one delivery sent to the database, whether it got to the end, and Ana's points then. */
    record Delivered(List<String> statements, boolean finished, int points) {}

    record Run(List<Delivered> deliveries) {}

    static class Stopped extends Error {}

    /** Stops the consumer right after the first commit, as a crash there would. */
    static class CrashAfterCommit implements TransactionExecutionListener {

        final AtomicBoolean armed = new AtomicBoolean(true);

        @Override
        public void afterCommit(TransactionExecution transaction, Throwable failure) {
            // Only a transaction of the consumer's own: the lookup by save() is not one.
            if (!transaction.isReadOnly() && armed.compareAndSet(true, false)) throw new Stopped();
        }
    }

    @Test
    void recordsOneMessageDeliveredTwiceThreeWays() throws Exception {
        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("save", run(SaveFirst.class));
        runs.put("insert", run(InsertFirst.class));
        runs.put("none", run(NoMemory.class));

        assertThat(points(runs.get("none"))).containsExactly(10, 20);
        assertThat(points(runs.get("save"))).containsExactly(10, 20);
        assertThat(points(runs.get("insert"))).containsExactly(10, 10);
        // save() looked the id up, found it, and said nothing: no insert the second time.
        assertThat(second(runs.get("save"))).anyMatch(sql -> sql.startsWith("select") && sql.contains("handled"));
        assertThat(second(runs.get("save"))).noneMatch(sql -> sql.startsWith("insert"));
        assertThat(second(runs.get("insert"))).noneMatch(sql -> sql.startsWith("update account"));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("delivery", Recording.source(Delivery.class));
        recording.put("mailbox", Recording.source(Mailbox.class));
        recording.put("message", Recording.source(Message.class));
        recording.put("interface", Recording.source(Points.class));
        recording.put("save", Recording.source(SaveFirst.class));
        recording.put("insert", Recording.source(InsertFirst.class));
        recording.put("none", Recording.source(NoMemory.class));
        recording.put("handled", Recording.source(Handled.class));
        recording.put("runner", Recording.source(PointsRunner.class));
        recording.put("schema", Files.readString(Path.of("src/main/resources/points-schema.sql")).strip());
        Recording.save("the-same-message-twice", recording);
    }

    private static List<Integer> points(Run run) {
        return run.deliveries().stream().map(Delivered::points).toList();
    }

    private static List<String> second(Run run) {
        return run.deliveries().get(1).statements();
    }

    static final String[] SCHEMA = {
        "--spring.sql.init.mode=always", "--spring.sql.init.schema-locations=classpath:points-schema.sql"
    };

    static ConfigurableApplicationContext start(Database database, Class<?>... classes) {
        return new SpringApplicationBuilder(App.class).sources(classes).run(database.settings(SCHEMA));
    }

    static int anas(Database database) {
        return database.sql().sql("select points from account").query(Integer.class).single();
    }

    private static Run run(Class<? extends Points> points) {
        Database database = Database.empty();
        List<String> statements = new ArrayList<>();
        var crash = new CrashAfterCommit();
        try (var app = new SpringApplicationBuilder(App.class)
                .sources(Mailbox.class, Delivery.class, points)
                .initializers(context -> {
                    context.getBeanFactory().registerSingleton("watch", new JdbcWatch(call -> {
                        if (call.kind().equals("execute")) statements.add(call.sql());
                        if (call.kind().equals("commit")) statements.add("COMMIT");
                    }));
                    context.getBeanFactory().registerSingleton("crash", crash);
                })
                .run(database.settings(SCHEMA))) {
            Delivery delivery = app.getBean(Delivery.class);
            List<Delivered> deliveries = new ArrayList<>();
            statements.clear();

            assertThatThrownBy(delivery::deliverOne).isInstanceOf(Stopped.class);
            deliveries.add(new Delivered(List.copyOf(statements), false, anas(database)));
            statements.clear();

            delivery.deliverOne();
            deliveries.add(new Delivered(List.copyOf(statements), true, anas(database)));

            // Nothing is left to deliver.
            assertThat(app.getBean(Mailbox.class).next()).isEmpty();
            return new Run(deliveries);
        }
    }
}
