package springlab.savedwithoutsave;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.Recording;
import springlab.testing.Database;
import springlab.testing.SqlLog;
import springlab.testing.SqlLog.Event;

/** Asks for a sale price three ways, with open-in-view on and off, and records what was written. */
class SavedWithoutSaveTest {

    /** The answer to the request, the price left in the table and every step on the way. */
    record Run(int answered, int stored, List<Event> events) {}

    /** The same code with open-in-view on, which is the default, and off. */
    record Both(Run on, Run off) {}

    @Test
    void recordsWhatOneRequestWrites() throws Exception {
        Map<String, Both> runs = new LinkedHashMap<>();
        runs.put("transactional", both(TransactionalDiscount.class));
        runs.put("readOnly", both(ReadOnlyDiscount.class));
        runs.put("plain", both(PlainDiscount.class));

        // With open-in-view, the request keeps what it loaded, and all three write 8.
        for (var run : runs.values()) {
            assertThat(run.on().stored()).isEqualTo(8);
            assertThat(run.on().answered()).isEqualTo(8);
            assertThat(run.off().answered()).isEqualTo(8);
        }
        assertThat(runs.get("transactional").off().stored()).isEqualTo(8);
        assertThat(runs.get("readOnly").off().stored()).isEqualTo(10);
        assertThat(runs.get("plain").off().stored()).isEqualTo(10);

        // Who sends the UPDATE: the method's own commit, or the commit of the visit counter.
        assertThat(updatedBy(runs.get("transactional").on())).containsExactly("TransactionalDiscount.salePrice");
        assertThat(updatedBy(runs.get("transactional").off())).containsExactly("TransactionalDiscount.salePrice");
        assertThat(updatedBy(runs.get("readOnly").on())).containsExactly("Visits.count");
        assertThat(updatedBy(runs.get("plain").on())).containsExactly("Visits.count");
        assertThat(updatedBy(runs.get("readOnly").off())).isEmpty();
        assertThat(updatedBy(runs.get("plain").off())).isEmpty();

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("transactional", Recording.source(TransactionalDiscount.class));
        recording.put("readOnly", Recording.source(ReadOnlyDiscount.class));
        recording.put("plain", Recording.source(PlainDiscount.class));
        recording.put("controller", Recording.source(SaleController.class));
        recording.put("visits", Recording.source(Visits.class));
        recording.put("product", Recording.source(Product.class));
        recording.put("repository", Recording.source(ProductRepository.class));
        recording.put("untouched", Recording.source(UntouchedDiscount.class));
        Recording.save("saved-without-save", recording);
    }

    /** The transaction that was open each time an UPDATE was sent. */
    static List<String> updatedBy(Run run) {
        String open = "";
        List<String> updates = new ArrayList<>();
        for (Event event : run.events()) {
            if (event.kind().equals("begin")) open = event.text();
            if (event.kind().equals("sql") && event.text().startsWith("update")) updates.add(open);
        }
        return updates;
    }

    static ConfigurableApplicationContext start(Database database, Class<?> discount, boolean openInView) {
        var app = new SpringApplicationBuilder(App.class, SaleController.class, discount, Visits.class, SqlLog.class)
                .run(database.settings(
                        "--spring.jpa.hibernate.ddl-auto=create", "--spring.jpa.open-in-view=" + openInView));
        database.sql().sql("insert into product (id, name, price) values (1, 'Mug', 10)").update();
        SqlLog.clear();
        return app;
    }

    static int get(ConfigurableApplicationContext app, String path) throws Exception {
        try (var http = HttpClient.newHttpClient()) {
            var response = http.send(
                    HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                                    + app.getEnvironment().getProperty("local.server.port") + path))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).isEqualTo(200);
            return Integer.parseInt(response.body());
        }
    }

    static int stored(Database database) {
        return database.sql().sql("select price from product where id = 1").query(Integer.class).single();
    }

    private static Both both(Class<?> discount) throws Exception {
        return new Both(run(discount, true), run(discount, false));
    }

    private static Run run(Class<?> discount, boolean openInView) throws Exception {
        Database database = Database.empty();
        try (var app = start(database, discount, openInView)) {
            int answered = get(app, "/products/1/sale-price");
            return new Run(answered, stored(database), SqlLog.events());
        }
    }
}
