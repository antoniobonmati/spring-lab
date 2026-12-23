package springlab.avaluefromthepath;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import springlab.Recording;
import springlab.Web;
import springlab.avaluefromthepath.buildit.PageController;

/** Asks for books by the number in the path and records what each path got back. */
@SpringBootTest(
        classes = PathValueTest.App.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.address=127.0.0.1")
class PathValueTest {

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @Import(BookController.class)
    static class App {}

    /** "body" is a success's text. */
    record Exchange(String path, int status, String body) {}

    @Autowired
    ConfigurableApplicationContext server;

    @MockitoSpyBean
    BookController controller;

    @Test
    void recordsWhatEachPathAnswers() throws Exception {
        List<Exchange> exchanges = new ArrayList<>();
        for (String path : List.of("/books/two", "/books/2", "/books/42", "/books", "/books/2/3")) {
            exchanges.add(exchange(server, path));
        }
        assertThat(exchanges)
                .containsExactly(
                        new Exchange("/books/two", 400, null),
                        new Exchange("/books/2", 200, "Book number 2"),
                        new Exchange("/books/42", 200, "Book number 42"),
                        new Exchange("/books", 404, null),
                        new Exchange("/books/2/3", 404, null));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("exchanges", exchanges);
        recording.put("controller", Recording.source(BookController.class));
        recording.put("solution", Recording.source(PageController.class));
        Recording.save("a-value-from-the-path", recording);
    }

    @Test
    void theMethodNeverRunsForTextThatIsNoNumber() throws Exception {
        assertThat(exchange(server, "/books/two").status()).isEqualTo(400);

        verify(controller, never()).book(anyInt());
    }

    @RestController
    static class Shelf {
        @GetMapping("/shelf/{id}")
        String any(@PathVariable String id) {
            return "Shelf " + id;
        }

        @GetMapping("/shelf/new")
        String newShelf() {
            return "A new shelf";
        }

        @GetMapping("/box/{id}")
        String box(@PathVariable("id") long number) {
            return "Box " + number;
        }
    }

    /** "In depth": fixed text wins, a String takes any text, and names can differ when said. */
    @Test
    void whatElseAPathCanDo() throws Exception {
        try (var app = Web.start(Elsewhere.class, Shelf.class)) {
            assertThat(exchange(app, "/shelf/new").body()).isEqualTo("A new shelf");
            assertThat(exchange(app, "/shelf/two").body()).isEqualTo("Shelf two");
            assertThat(exchange(app, "/box/5000000000").body()).isEqualTo("Box 5000000000");
        }
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class Elsewhere {}

    /** "Now build it": two values from one path, and text for a number is refused. */
    @Test
    void theSolutionReadsTwoNumbers() throws Exception {
        try (var app = Web.start(Elsewhere.class, PageController.class)) {
            assertThat(exchange(app, "/books/3/pages/7").body()).isEqualTo("Book 3, page 7");
            assertThat(exchange(app, "/books/3/pages/x").status()).isEqualTo(400);
        }
    }

    private static Exchange exchange(ConfigurableApplicationContext app, String path) throws Exception {
        var response = Web.send(app, "GET", path);
        return new Exchange(path, response.statusCode(), response.statusCode() == 200 ? response.body() : null);
    }
}
