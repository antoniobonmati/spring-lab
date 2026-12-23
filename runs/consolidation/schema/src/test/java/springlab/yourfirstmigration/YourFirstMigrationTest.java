package springlab.yourfirstmigration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.core.NestedExceptionUtils;
import springlab.Recording;
import springlab.testing.Database;
import springlab.testing.Database.Script;

/** Starts the shop, changes a migration, starts it again, and records what happened. */
class YourFirstMigrationTest {

    record Entry(String version, String description, boolean success) {}

    record Tables(List<Entry> history, List<String> columns, int products) {}

    record Restart(List<Script> files, boolean started, String error, Tables after) {}

    private static final String V1 = "yourfirstmigration/v1/V1__create_product.sql";

    @Test
    void recordsTheNextStartAfterEachChange() throws Exception {
        Map<String, Restart> runs = new LinkedHashMap<>();
        runs.put("columnInV1", restart(
                List.of("yourfirstmigration/column-in-v1/V1__create_product.sql"),
                "yourfirstmigration/column-in-v1"));
        runs.put("commentInV1", restart(
                List.of("yourfirstmigration/comment-in-v1/V1__create_product.sql"),
                "yourfirstmigration/comment-in-v1"));
        runs.put("newFile", restart(
                List.of(V1, "yourfirstmigration/v2/V2__add_price.sql"),
                "yourfirstmigration/v1", "yourfirstmigration/v2"));

        Entry first = new Entry("1", "create product", true);
        List<String> columns = List.of("id", "name");

        // A migration that already ran must not change, not even in a comment.
        for (String change : List.of("columnInV1", "commentInV1")) {
            Restart run = runs.get(change);
            assertThat(run.started()).isFalse();
            assertThat(run.error()).isEqualTo("Migration checksum mismatch for migration version 1");
            assertThat(run.after()).isEqualTo(new Tables(List.of(first), columns, 2));
        }
        // The comment really is all that changed.
        assertThat(code(Script.of("yourfirstmigration/comment-in-v1/V1__create_product.sql")))
                .isEqualTo(code(Script.of(V1)));

        // A new file runs once, after the ones that already ran.
        Restart run = runs.get("newFile");
        assertThat(run.started()).isTrue();
        assertThat(run.error()).isNull();
        assertThat(run.after()).isEqualTo(new Tables(
                List.of(first, new Entry("2", "add price", true)),
                List.of("id", "name", "price"),
                2));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("v1", Script.of(V1));
        recording.put("before", new Tables(List.of(first), columns, 2));
        recording.put("runs", runs);
        recording.put("app", Recording.source(ShopApp.class));
        recording.put("oneUnderscore",
                Script.of("yourfirstmigration/one-underscore/V2_add_price.sql"));
        recording.put("book", Script.of("migration/V1__create_book.sql"));
        recording.put("author", Script.of("migration/V2__add_author.sql"));
        Recording.save("your-first-migration", recording);
    }

    private static List<String> code(Script script) {
        return script.sql().lines().filter(line -> !line.startsWith("--")).toList();
    }

    /** Yesterday the shop started with V1 and got two products. Today it starts with a change. */
    private static Restart restart(List<String> files, String... folders) throws Exception {
        Database database = Database.empty();
        database.start(ShopApp.class, "yourfirstmigration/v1");
        database.sql().sql("insert into product (name) values ('Apple'), ('Bread')").update();
        assertThat(tables(database))
                .isEqualTo(new Tables(
                        List.of(new Entry("1", "create product", true)), List.of("id", "name"), 2));

        String error = null;
        try {
            database.start(ShopApp.class, folders);
        } catch (Exception failure) {
            error = NestedExceptionUtils.getMostSpecificCause(failure).getMessage().lines()
                    .filter(line -> line.startsWith("Migration checksum mismatch"))
                    .findFirst()
                    .orElseThrow();
        }
        List<Script> scripts = new ArrayList<>();
        for (String file : files) scripts.add(Script.of(file));
        return new Restart(scripts, error == null, error, tables(database));
    }

    static Tables tables(Database database) {
        return new Tables(
                database.sql()
                        .sql("select version, description, success from flyway_schema_history "
                                + "order by installed_rank")
                        .query(Entry.class)
                        .list(),
                database.columns("product"),
                database.sql().sql("select count(*) from product").query(Integer.class).single());
    }
}
