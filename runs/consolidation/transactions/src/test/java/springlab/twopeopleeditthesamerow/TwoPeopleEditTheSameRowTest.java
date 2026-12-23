package springlab.twopeopleeditthesamerow;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.Recording;
import springlab.transactions.Database;
import springlab.transactions.SqlLog;
import tools.jackson.databind.json.JsonMapper;

/** Two people open the same product, and save one after the other. Records each step. */
class TwoPeopleEditTheSameRowTest {

    /** What one person was shown, what they sent, the answer and the SQL that changed the row. */
    record Edit(ProductForm opened, ProductForm sent, int status, List<String> updates) {}

    record Row(String name, int price, long version) {}

    record Run(Edit ana, Edit ben, Row row) {}

    static final String V1 = "twopeopleeditthesamerow/v1";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Test
    void recordsTwoEditsOfTheSameProduct() throws Exception {
        Run unversioned = run(springlab.twopeopleeditthesamerow.unversioned.ShopApp.class,
                springlab.twopeopleeditthesamerow.unversioned.CopiesTheForm.class);
        Run ignored = run(springlab.twopeopleeditthesamerow.versioned.ShopApp.class,
                springlab.twopeopleeditthesamerow.versioned.CopiesTheForm.class);
        Run carried = run(springlab.twopeopleeditthesamerow.versioned.ShopApp.class,
                springlab.twopeopleeditthesamerow.versioned.SavesTheVersion.class);

        assertThat(List.of(unversioned.ana().status(), unversioned.ben().status()))
                .containsExactly(200, 200);
        assertThat(unversioned.row()).isEqualTo(new Row("Big mug", 10, 0));
        // @Version alone changes nothing that the two people can see.
        assertThat(List.of(ignored.ana().status(), ignored.ben().status()))
                .containsExactly(200, 200);
        assertThat(ignored.row()).isEqualTo(new Row("Big mug", 10, 2));
        assertThat(ignored.ben().opened().version()).isZero();
        assertThat(List.of(carried.ana().status(), carried.ben().status()))
                .containsExactly(200, 409);
        assertThat(carried.row()).isEqualTo(new Row("Mug", 12, 1));
        assertThat(carried.ben().updates()).isEmpty();
        assertThat(carried.ana().updates()).singleElement().asString()
                .contains("where id=? and version=?");

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("unversioned", unversioned);
        runs.put("ignored", ignored);
        runs.put("carried", carried);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("before", new Row("Mug", 10, 0));
        recording.put("runs", runs);
        recording.put("unversioned", Recording.source(
                springlab.twopeopleeditthesamerow.unversioned.CopiesTheForm.class));
        recording.put("versioned", Recording.source(
                springlab.twopeopleeditthesamerow.versioned.CopiesTheForm.class));
        recording.put("carried", Recording.source(
                springlab.twopeopleeditthesamerow.versioned.SavesTheVersion.class));
        recording.put("entity", Recording.source(
                springlab.twopeopleeditthesamerow.versioned.Product.class));
        recording.put("controller", Recording.source(ProductController.class));
        recording.put("handler", Recording.source(StaleForm.class));
        recording.put("migration", Files.readString(Path.of(
                        "src/main/resources/db/twopeopleeditthesamerow/buildit/V1__create_book.sql"))
                .strip());
        recording.put("book",
                Recording.source(springlab.twopeopleeditthesamerow.buildit.Book.class));
        recording.put("bookController",
                Recording.source(springlab.twopeopleeditthesamerow.buildit.BookController.class));
        Recording.save("two-people-edit-the-same-row", recording);
    }

    private static Run run(Class<?> application, Class<? extends ProductForms> forms)
            throws Exception {
        Database database = Database.empty();
        try (var app = new SpringApplicationBuilder(
                                application, forms, ProductController.class, StaleForm.class)
                        .run(database.settings(V1));
                var http = HttpClient.newHttpClient()) {
            URI product = URI.create("http://127.0.0.1:"
                    + app.getEnvironment().getProperty("local.server.port") + "/products/1");

            // Both open the form before either saves.
            ProductForm ana = open(http, product);
            ProductForm ben = open(http, product);
            Edit first = save(http, product, ana,
                    new ProductForm(ana.name(), 12, ana.version()));
            Edit second = save(http, product, ben,
                    new ProductForm("Big mug", ben.price(), ben.version()));

            Row row = database.sql()
                    .sql("select name, price, version from product")
                    .query(Row.class)
                    .single();
            return new Run(first, second, row);
        }
    }

    private static ProductForm open(HttpClient http, URI product) throws Exception {
        var response = http.send(
                HttpRequest.newBuilder(product).build(), HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        return JSON.readValue(response.body(), ProductForm.class);
    }

    private static Edit save(HttpClient http, URI product, ProductForm opened, ProductForm sent)
            throws Exception {
        SqlLog.clear();
        var response = http.send(
                HttpRequest.newBuilder(product)
                        .header("Content-Type", "application/json")
                        .PUT(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(sent)))
                        .build(),
                HttpResponse.BodyHandlers.discarding());
        List<String> updates = SqlLog.statements().stream()
                .filter(sql -> sql.startsWith("update"))
                .toList();
        return new Edit(opened, sent, response.statusCode(), updates);
    }
}
