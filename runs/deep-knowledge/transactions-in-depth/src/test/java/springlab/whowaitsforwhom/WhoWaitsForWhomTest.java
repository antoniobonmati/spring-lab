package springlab.whowaitsforwhom;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.Recording;
import springlab.testing.Database;

/** One transaction takes a lock three ways, another does three things. Who has to wait? */
class WhoWaitsForWhomTest {

    /** The lock on the row, the statement that took it, and the lock the second one waited for. */
    record Run(String rowLock, String statement, String waitsFor) {}

    @Test
    void recordsNinePairs() throws Exception {
        Map<Hold, Map<Act, Run>> runs = new LinkedHashMap<>();
        for (Hold hold : Hold.values()) {
            Map<Act, Run> byAct = new LinkedHashMap<>();
            for (Act act : Act.values()) {
                byAct.put(act, run(hold, act));
            }
            runs.put(hold, byAct);
        }

        runs.forEach((hold, byAct) -> {
            // A plain read never waits, and another update of the row always does.
            assertThat(byAct.get(Act.READ).waitsFor()).isEmpty();
            assertThat(byAct.get(Act.UPDATE).waitsFor()).isEqualTo("ShareLock on transactionid");
        });
        assertThat(runs.get(Hold.UPDATE).get(Act.INSERT_BOOK).waitsFor()).isEmpty();
        assertThat(runs.get(Hold.FOR_UPDATE).get(Act.INSERT_BOOK).waitsFor()).isEqualTo("ShareLock on transactionid");
        assertThat(runs.get(Hold.PESSIMISTIC_WRITE).get(Act.INSERT_BOOK).waitsFor()).isEmpty();

        assertThat(runs.get(Hold.UPDATE).get(Act.READ).rowLock()).isEqualTo("No Key Update");
        assertThat(runs.get(Hold.FOR_UPDATE).get(Act.READ).rowLock()).isEqualTo("For Update");
        assertThat(runs.get(Hold.PESSIMISTIC_WRITE).get(Act.READ).rowLock()).isEqualTo("For No Key Update");
        assertThat(runs.get(Hold.PESSIMISTIC_WRITE).get(Act.READ).statement()).contains("for no key update");

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("first", Recording.source(First.class));
        recording.put("second", Recording.source(Second.class));
        recording.put("repository", Recording.source(AuthorRepository.class));
        recording.put("schema", Files.readString(Path.of("src/main/resources/library-schema.sql")).strip());
        recording.put("author", Recording.source(Author.class));
        recording.put("lockedAuthor", Recording.source(springlab.whowaitsforwhom.buildit.LockedAuthor.class));
        recording.put("newBook", Recording.source(springlab.whowaitsforwhom.buildit.NewBook.class));
        recording.put("runner", Recording.source(springlab.whowaitsforwhom.buildit.BookRunner.class));
        Recording.save("who-waits-for-whom", recording);
    }

    static ConfigurableApplicationContext start(Database database, Class<?>... classes) {
        return new SpringApplicationBuilder(App.class)
                .sources(classes)
                .run(database.settings(
                        "--spring.sql.init.mode=always", "--spring.sql.init.schema-locations=classpath:library-schema.sql"));
    }

    private static Run run(Hold hold, Act act) {
        Database database = Database.empty();
        var watching = new Watching(database);
        try (var app = start(database, First.class, Second.class)) {
            var second = new AtomicReference<CompletableFuture<Void>>();
            var seen = new AtomicReference<Run>();
            app.getBean(First.class).lockAndKeep(hold, () -> {
                String lock = watching.rowLock();
                String statement = watching.holderStatement();
                second.set(CompletableFuture.runAsync(() -> app.getBean(Second.class).tries(act)));
                seen.set(new Run(lock, statement, watching.waitsFor(second.get())));
            });
            second.get().join(); // the first has committed: nothing is left to wait for
            return seen.get();
        }
    }
}
