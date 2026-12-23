package springlab.filterwiththequery;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;
import springlab.Recording;
import springlab.Web;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Asks both versions of the list for the same four addresses and records what each gave. */
class QueryTest {

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class App {}

    /** "titles" is the list a success answered with. */
    record Exchange(String path, int status, List<String> titles) {}

    private static final List<String> PATHS =
            List.of("/books", "/books?author=Austen", "/books?author=Tolkien", "/books?autor=Austen");

    private static final List<String> ALL = List.of("Emma", "Kindred", "Persuasion");
    private static final List<String> AUSTEN = List.of("Emma", "Persuasion");

    @Test
    void recordsTheSameAddressesWithTheParameterRequiredAndNot() throws Exception {
        List<Exchange> required = ask(BookController.class);
        List<Exchange> optional = ask(springlab.filterwiththequery.optional.BookController.class);

        assertThat(required)
                .containsExactly(
                        new Exchange("/books", 400, null),
                        new Exchange("/books?author=Austen", 200, AUSTEN),
                        new Exchange("/books?author=Tolkien", 200, List.of()),
                        new Exchange("/books?autor=Austen", 400, null));
        assertThat(optional)
                .containsExactly(
                        new Exchange("/books", 200, ALL),
                        new Exchange("/books?author=Austen", 200, AUSTEN),
                        new Exchange("/books?author=Tolkien", 200, List.of()),
                        new Exchange("/books?autor=Austen", 200, ALL));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        try (var app = Web.start(App.class, BookController.class)) {
            // The shelf the page draws is the controller's own list.
            recording.put("books", ReflectionTestUtils.getField(app.getBean(BookController.class), "books"));
        }
        recording.put("required", required);
        recording.put("optional", optional);
        recording.put("requiredController", Recording.source(BookController.class));
        recording.put(
                "optionalController",
                Recording.source(springlab.filterwiththequery.optional.BookController.class));
        recording.put("book", Recording.source(Book.class));
        recording.put("solution", Recording.source(springlab.filterwiththequery.buildit.BookController.class));
        Recording.save("filter-with-the-query", recording);
    }

    /** "Now build it": a limit that may be left out, and must be a number. */
    @Test
    void theSolutionLimitsTheList() throws Exception {
        try (var app = Web.start(App.class, springlab.filterwiththequery.buildit.BookController.class)) {
            assertThat(exchange(app, "/books").titles()).isEqualTo(ALL);
            assertThat(exchange(app, "/books?limit=1").titles()).containsExactly("Emma");
            assertThat(exchange(app, "/books?limit=x").status()).isEqualTo(400);
        }
    }

    private static List<Exchange> ask(Class<?> controller) throws Exception {
        try (var app = Web.start(App.class, controller)) {
            var exchanges = new ArrayList<Exchange>();
            for (String path : PATHS) {
                exchanges.add(exchange(app, path));
            }
            return exchanges;
        }
    }

    private static Exchange exchange(ConfigurableApplicationContext app, String path) throws Exception {
        var response = Web.send(app, "GET", path);
        List<String> titles = response.statusCode() == 200
                ? JsonMapper.shared().readValue(response.body(), new TypeReference<List<String>>() {})
                : null;
        return new Exchange(path, response.statusCode(), titles);
    }
}
