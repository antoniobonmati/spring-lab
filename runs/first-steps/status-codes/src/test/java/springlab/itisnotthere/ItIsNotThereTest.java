package springlab.itisnotthere;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import springlab.Recording;
import springlab.Web;

/** Asks three controllers for a book that is there and for one that is not. */
class ItIsNotThereTest {

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class App {}

    /** "body" is empty when the response had none. */
    record Exchange(String version, String path, int status, String body) {}

    private static final String SETTING = "spring.mvc.problemdetails.enabled=true";
    private static final String EMMA = "{\"id\":1,\"title\":\"Emma\"}";
    private static final String NO_BOOK =
            "{\"detail\":\"There is no book 99\",\"status\":404,\"title\":\"Not Found\"}";

    @Test
    void recordsWhatEachControllerSaysAboutBook99() throws Exception {
        List<Exchange> exchanges = new ArrayList<>();
        ask(exchanges, "null", List.of(), springlab.itisnotthere.nothing.BookController.class);
        ask(exchanges, "optional", List.of(), springlab.itisnotthere.optional.BookController.class);
        ask(exchanges, "thrown", List.of("--" + SETTING), springlab.itisnotthere.thrown.BookController.class);

        assertThat(exchanges)
                .containsExactly(
                        new Exchange("null", "/books/1", 200, EMMA),
                        new Exchange("null", "/books/99", 200, ""),
                        new Exchange("optional", "/books/1", 200, EMMA),
                        new Exchange("optional", "/books/99", 404, ""),
                        new Exchange("thrown", "/books/1", 200, EMMA),
                        new Exchange("thrown", "/books/99", 404, NO_BOOK));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("exchanges", exchanges);
        recording.put("setting", SETTING);
        recording.put("nothing", Recording.source(springlab.itisnotthere.nothing.BookController.class));
        recording.put("optional", Recording.source(springlab.itisnotthere.optional.BookController.class));
        recording.put("thrown", Recording.source(springlab.itisnotthere.thrown.BookController.class));
        recording.put("solution", Recording.source(springlab.itisnotthere.buildit.BookController.class));
        Recording.save("it-is-not-there", recording);
    }

    /** "In depth": an unknown path is 404 by itself, and the sentence is only sent with problem details. */
    @Test
    void theOtherKindOfNotFound() throws Exception {
        try (var app = Web.start(App.class, springlab.itisnotthere.thrown.BookController.class)) {
            assertThat(Web.send(app, "GET", "/bok/1").statusCode()).isEqualTo(404);

            var missing = Web.send(app, "GET", "/books/99");
            assertThat(missing.statusCode()).isEqualTo(404);
            assertThat(missing.body()).contains("timestamp").doesNotContain("There is no book");
        }
    }

    /** "Now build it": 204 the first time, 404 the second. */
    @Test
    void theSolutionSaysWhetherThereWasABook() throws Exception {
        try (var app = Web.start(App.class, springlab.itisnotthere.buildit.BookController.class)) {
            assertThat(Web.send(app, "DELETE", "/books/1").statusCode()).isEqualTo(204);
            assertThat(Web.send(app, "DELETE", "/books/1").statusCode()).isEqualTo(404);
            assertThat(Web.send(app, "DELETE", "/books/99").statusCode()).isEqualTo(404);
        }
    }

    private static void ask(List<Exchange> exchanges, String version, List<String> settings, Class<?> controller)
            throws Exception {
        try (var app = Web.start(settings, App.class, controller)) {
            for (String path : List.of("/books/1", "/books/99")) {
                var response = Web.send(app, "GET", path);
                exchanges.add(new Exchange(version, path, response.statusCode(), response.body()));
            }
        }
    }
}
