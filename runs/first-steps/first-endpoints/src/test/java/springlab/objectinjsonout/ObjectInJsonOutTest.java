package springlab.objectinjsonout;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.Recording;
import springlab.Web;

/** Adds a book to two controllers whose records differ in one method's name. */
class ObjectInJsonOutTest {

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class App {}

    record Exchange(String sent, String received) {}

    private static final String EMMA = "{\"title\":\"Emma\",\"pages\":474}";
    private static final String WITH_AN_ID = "{\"id\":999,\"title\":\"Emma\",\"pages\":474}";

    @Test
    void recordsTheJsonOfARecordWithOneMoreMethod() throws Exception {
        Exchange isLong;
        Exchange withAnId;
        try (var app = Web.start(App.class, BookController.class)) {
            isLong = add(app, EMMA);
            withAnId = add(app, WITH_AN_ID);
        }
        Exchange longRead;
        try (var app = Web.start(App.class, springlab.objectinjsonout.renamed.BookController.class)) {
            longRead = add(app, EMMA);
        }

        assertThat(isLong.received()).isEqualTo("{\"id\":1,\"title\":\"Emma\",\"pages\":474,\"long\":true}");
        assertThat(longRead.received()).isEqualTo("{\"id\":1,\"title\":\"Emma\",\"pages\":474}");
        // The client's id is not part of NewBook: the controller's own count wins.
        assertThat(withAnId.received()).startsWith("{\"id\":2,");

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("isLong", isLong);
        recording.put("longRead", longRead);
        recording.put("withAnId", withAnId);
        recording.put("newBook", Recording.source(NewBook.class));
        recording.put("book", Recording.source(Book.class));
        recording.put("renamedBook", Recording.source(springlab.objectinjsonout.renamed.Book.class));
        recording.put("controller", Recording.source(BookController.class));
        recording.put("solutionBook", Recording.source(springlab.objectinjsonout.buildit.Book.class));
        recording.put("solution", Recording.source(springlab.objectinjsonout.buildit.BookController.class));
        Recording.save("object-in-json-out", recording);
    }

    /** "Now build it": GET and POST share a path, and getShelf() adds "shelf". */
    @Test
    void theSolutionListsWhatWasAddedWithItsShelf() throws Exception {
        try (var app = Web.start(App.class, springlab.objectinjsonout.buildit.BookController.class)) {
            add(app, EMMA);

            assertThat(Web.send(app, "GET", "/books").body())
                    .isEqualTo("[{\"id\":1,\"title\":\"Emma\",\"pages\":474,\"shelf\":\"E\"}]");
        }
    }

    private static Exchange add(ConfigurableApplicationContext app, String body) throws Exception {
        var response = Web.post(app, "/books", "application/json", body);
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Content-Type")).hasValue("application/json");
        return new Exchange(body, response.body());
    }
}
