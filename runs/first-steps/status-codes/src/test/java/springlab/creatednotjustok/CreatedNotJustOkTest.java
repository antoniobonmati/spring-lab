package springlab.creatednotjustok;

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
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import springlab.Recording;
import springlab.Web;
import springlab.creatednotjustok.buildit.AuthorController;

/** Adds one book through three controllers and records what each response holds. */
class CreatedNotJustOkTest {

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class App {}

    /** "location" is null when the response has no such header. */
    record Exchange(String version, int status, String location, String body) {}

    record Follow(String path, int status, String body) {}

    private static final String JSON = "application/json";
    private static final String EMMA = "{\"title\":\"Emma\"}";

    @Test
    void recordsWhatEachControllerAnswers() throws Exception {
        List<Exchange> exchanges = new ArrayList<>();
        Follow follow;
        try (var app = Web.start(App.class, springlab.creatednotjustok.plain.BookController.class)) {
            exchanges.add(add(app, "plain"));
        }
        try (var app = Web.start(App.class, springlab.creatednotjustok.status.BookController.class)) {
            exchanges.add(add(app, "status"));
        }
        try (var app = Web.start(App.class, springlab.creatednotjustok.entity.BookController.class)) {
            Exchange added = add(app, "entity");
            exchanges.add(added);
            var found = Web.send(app, "GET", added.location());
            follow = new Follow(added.location(), found.statusCode(), found.body());
        }

        String book = "{\"id\":1,\"title\":\"Emma\"}";
        assertThat(exchanges)
                .containsExactly(
                        new Exchange("plain", 200, null, book),
                        new Exchange("status", 201, null, book),
                        new Exchange("entity", 201, "/books/1", book));
        assertThat(follow).isEqualTo(new Follow("/books/1", 200, book));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("sent", EMMA);
        recording.put("exchanges", exchanges);
        recording.put("follow", follow);
        recording.put("book", Recording.source(Book.class));
        recording.put("newBook", Recording.source(NewBook.class));
        recording.put("plain", Recording.source(springlab.creatednotjustok.plain.BookController.class));
        recording.put("status", Recording.source(springlab.creatednotjustok.status.BookController.class));
        recording.put("entity", Recording.source(springlab.creatednotjustok.entity.BookController.class));
        recording.put("solution", Recording.source(AuthorController.class));
        Recording.save("created-not-just-ok", recording);
    }

    @RestController
    static class Shelf {
        @DeleteMapping("/quiet")
        void delete() {}

        @PostMapping("/made")
        @ResponseStatus(HttpStatus.CREATED)
        String make(@RequestBody NewBook book) {
            if (book.title().isEmpty()) {
                throw new IllegalArgumentException("no title");
            }
            return "made";
        }
    }

    /** "In depth": nothing to return is still 200, and the status is only for a method that succeeds. */
    @Test
    void whatElseAStatusDoes() throws Exception {
        try (var app = Web.start(App.class, Shelf.class)) {
            var deleted = Web.send(app, "DELETE", "/quiet");
            assertThat(deleted.statusCode()).isEqualTo(200);
            assertThat(deleted.body()).isEmpty();

            assertThat(Web.post(app, "/made", JSON, EMMA).statusCode()).isEqualTo(201);
            assertThat(Web.post(app, "/made", JSON, "{\"title\":").statusCode()).isEqualTo(400);
            assertThat(Web.post(app, "/made", JSON, "{\"title\":\"\"}").statusCode()).isEqualTo(500);
        }
    }

    /** "Now build it": 201 with an address for a new author, 204 for one removed. */
    @Test
    void theSolutionCreatesAndRemoves() throws Exception {
        try (var app = Web.start(App.class, AuthorController.class)) {
            var added = Web.post(app, "/authors", JSON, "{\"name\":\"Austen\"}");

            assertThat(added.statusCode()).isEqualTo(201);
            assertThat(added.headers().firstValue("Location")).hasValue("/authors/1");
            assertThat(added.body()).isEqualTo("{\"id\":1,\"name\":\"Austen\"}");
            var removed = Web.send(app, "DELETE", "/authors/1");
            assertThat(removed.statusCode()).isEqualTo(204);
            assertThat(removed.body()).isEmpty();
        }
    }

    private static Exchange add(ConfigurableApplicationContext app, String version) throws Exception {
        var response = Web.post(app, "/books", JSON, EMMA);
        return new Exchange(
                version,
                response.statusCode(),
                response.headers().firstValue("Location").orElse(null),
                response.body());
    }
}
