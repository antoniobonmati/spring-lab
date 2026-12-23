package springlab.afterthecommit;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.Recording;
import springlab.testing.Database;
import springlab.testing.JdbcWatch;

/** Places an order whose AFTER_COMMIT listener saves a notification three ways. */
class AfterTheCommitTest {

    /** A statement, a commit or a line the listener logged, in the order they happened. */
    record Step(String kind, String text, boolean autoCommit) {}

    record Run(List<Step> steps, int orders, int notifications) {}

    static final String INSERT_NOTIFICATION = "insert into notification";

    @Test
    void recordsThreeWaysToSaveAfterTheCommit() throws Exception {
        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("save", run(SaveListener.class));
        runs.put("jdbc", run(JdbcListener.class));
        runs.put("newTransaction", run(NewTransactionListener.class));

        runs.values().forEach(run -> assertThat(run.orders()).isOne());
        assertThat(runs.get("save").notifications()).isZero();
        assertThat(runs.get("jdbc").notifications()).isOne();
        assertThat(runs.get("newTransaction").notifications()).isOne();

        // save() asked for an id and held the insert back for a commit that had already happened.
        assertThat(inserts(runs.get("save"))).isEmpty();
        // Plain SQL went out at once, on a connection that was back in auto-commit.
        assertThat(inserts(runs.get("jdbc"))).singleElement().extracting(Step::autoCommit).isEqualTo(true);
        assertThat(inserts(runs.get("newTransaction"))).singleElement().extracting(Step::autoCommit).isEqualTo(false);
        assertThat(commits(runs.get("save"))).isOne();
        assertThat(commits(runs.get("jdbc"))).isOne();
        assertThat(commits(runs.get("newTransaction"))).isEqualTo(2);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("orders", Recording.source(Orders.class));
        recording.put("save", Recording.source(SaveListener.class));
        recording.put("jdbc", Recording.source(JdbcListener.class));
        recording.put("newTransaction", Recording.source(NewTransactionListener.class));
        recording.put("placed", Recording.source(OrderPlaced.class));
        recording.put("purchase", Recording.source(Purchase.class));
        recording.put("notification", Recording.source(Notification.class));
        recording.put("purchases", Recording.source(PurchaseRepository.class));
        recording.put("notifications", Recording.source(NotificationRepository.class));
        recording.put("runner", Recording.source(OrderRunner.class));
        Recording.save("after-the-commit", recording);
    }

    private static List<Step> inserts(Run run) {
        return run.steps().stream()
                .filter(step -> step.text().startsWith(INSERT_NOTIFICATION))
                .toList();
    }

    private static long commits(Run run) {
        return run.steps().stream().filter(step -> step.kind().equals("commit")).count();
    }

    static ConfigurableApplicationContext start(Database database, List<Step> steps, Class<?>[] classes, String... more) {
        var settings = new ArrayList<>(List.of("--spring.jpa.hibernate.ddl-auto=create"));
        settings.addAll(List.of(more));
        var app = new SpringApplicationBuilder(App.class)
                .sources(classes)
                .initializers(context -> context.getBeanFactory().registerSingleton("watch", new JdbcWatch(
                        call -> steps.add(new Step(call.kind(), call.sql(), call.autoCommit())))))
                .run(database.settings(settings.toArray(String[]::new)));
        steps.clear(); // the tables were being made
        return app;
    }

    static int count(Database database, String table) {
        return database.sql().sql("select count(*) from " + table).query(Integer.class).single();
    }

    private static Run run(Class<?> listener) {
        Database database = Database.empty();
        List<Step> steps = new ArrayList<>();
        try (var app = start(database, steps, new Class<?>[] {Orders.class, listener})) {
            var said = new AppenderBase<ILoggingEvent>() {
                @Override
                protected void append(ILoggingEvent event) {
                    steps.add(new Step("listener", event.getFormattedMessage(), false));
                }
            };
            said.start();
            var logger = (Logger) LoggerFactory.getLogger(listener);
            logger.addAppender(said);
            app.getBean(Orders.class).place("coffee");
            logger.detachAppender(said);
            return new Run(steps, count(database, "purchase"), count(database, "notification"));
        }
    }
}
