package springlab.onerowoneobject;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.Recording;
import springlab.testing.Database;
import springlab.testing.SqlLog;
import springlab.testing.SqlLog.Event;

/** Reads a product, lets another transaction change it, reads it again four ways. */
class OneRowOneObjectTest {

    /** What the method got, what the table holds and every statement on the way. */
    record Run(Seen seen, int stored, List<Event> events) {}

    @Test
    void recordsFourWaysToReadAgain() throws Exception {
        Map<Way, Run> runs = new LinkedHashMap<>();
        for (Way way : Way.values()) {
            runs.put(way, run(way));
        }

        runs.values().forEach(run -> {
            assertThat(run.seen().first()).isEqualTo(10);
            assertThat(run.stored()).isEqualTo(12);
            // The first read and the second never give two objects.
            assertThat(run.seen().sameObject()).isTrue();
        });
        assertThat(runs.get(Way.BY_ID).seen().again()).isEqualTo(10);
        assertThat(secondRead(runs.get(Way.BY_ID))).isEmpty();
        assertThat(runs.get(Way.BY_QUERY).seen().again()).isEqualTo(10);
        assertThat(secondRead(runs.get(Way.BY_QUERY))).singleElement().asString().endsWith("where p1_0.id=?");
        // Chosen by the database because it costs 12, and it says 10.
        assertThat(runs.get(Way.BY_PRICE).seen().again()).isEqualTo(10);
        assertThat(secondRead(runs.get(Way.BY_PRICE))).singleElement().asString().endsWith("where p1_0.price=?");
        assertThat(runs.get(Way.REFRESH).seen().again()).isEqualTo(12);
        assertThat(secondRead(runs.get(Way.REFRESH))).hasSize(1);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("prices", Recording.source(Prices.class));
        recording.put("repository", Recording.source(ProductRepository.class));
        recording.put("product", Recording.source(Product.class));
        recording.put("check", Recording.source(springlab.onerowoneobject.buildit.PriceCheck.class));
        recording.put("raiser", Recording.source(springlab.onerowoneobject.buildit.PriceRaiser.class));
        recording.put("runner", Recording.source(springlab.onerowoneobject.buildit.PriceRunner.class));
        Recording.save("one-row-one-object", recording);
    }

    /** What the second read sent: everything after the other transaction. */
    static List<String> secondRead(Run run) {
        var after = run.events().stream()
                .dropWhile(event -> !event.kind().equals("meanwhile"))
                .filter(event -> event.kind().equals("sql"))
                .map(Event::text);
        return after.toList();
    }

    static ConfigurableApplicationContext start(Database database, Class<?>... classes) {
        var app = new SpringApplicationBuilder(App.class, SqlLog.class)
                .sources(classes)
                .web(WebApplicationType.NONE)
                .run(database.settings("--spring.jpa.hibernate.ddl-auto=create"));
        database.sql().sql("insert into product (id, name, price) values (1, 'Mug', 10)").update();
        SqlLog.clear();
        return app;
    }

    /** Somebody else, on a connection of their own, committed at once. */
    static Runnable raiseTo12(Database database) {
        return () -> {
            database.sql().sql("update product set price = 12 where id = 1").update();
            SqlLog.add("meanwhile", "update product set price = 12 where id = 1");
        };
    }

    static int stored(Database database) {
        return database.sql().sql("select price from product where id = 1").query(Integer.class).single();
    }

    private static Run run(Way way) {
        Database database = Database.empty();
        try (var app = start(database, Prices.class)) {
            Seen seen = app.getBean(Prices.class).readTwice(1, way, raiseTo12(database));
            return new Run(seen, stored(database), SqlLog.events());
        }
    }
}
