package springlab.receivejson;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.Recording;
import springlab.Web;
import springlab.receivejson.buildit.PeopleController;

/** Posts seven bodies to one record and records what arrived. */
class ReceiveJsonTest {

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class App {}

    /** "answer" is the text of a success. */
    record Exchange(String name, String contentType, String body, int status, String answer) {}

    private static final String JSON = "application/json";

    @Test
    void recordsWhatEachBodyBecomes() throws Exception {
        List<Exchange> exchanges = new ArrayList<>();
        try (var app = Web.start(App.class, BookController.class)) {
            exchanges.add(send(app, "misspelled", JSON, "{\"titel\":\"Emma\",\"pages\":474}"));
            exchanges.add(send(app, "right", JSON, "{\"title\":\"Emma\",\"pages\":474}"));
            exchanges.add(send(app, "extra", JSON, "{\"title\":\"Emma\",\"pages\":474,\"color\":\"red\"}"));
            exchanges.add(send(app, "quoted", JSON, "{\"title\":\"Emma\",\"pages\":\"474\"}"));
            exchanges.add(send(app, "missing", JSON, "{\"title\":\"Emma\"}"));
            exchanges.add(send(app, "cut", JSON, "{\"title\":\"Emma\","));
            // What curl sends for -d when nothing says it is JSON.
            exchanges.add(send(
                    app, "undeclared", "application/x-www-form-urlencoded", "{\"title\":\"Emma\",\"pages\":474}"));
        }
        assertThat(exchanges)
                .extracting(Exchange::name, Exchange::status, Exchange::answer)
                .containsExactly(
                        tuple("misspelled", 200, "Got null, 474 pages"),
                        tuple("right", 200, "Got Emma, 474 pages"),
                        tuple("extra", 200, "Got Emma, 474 pages"),
                        tuple("quoted", 200, "Got Emma, 474 pages"),
                        tuple("missing", 400, null),
                        tuple("cut", 400, null),
                        tuple("undeclared", 415, null));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("exchanges", exchanges);
        recording.put("book", Recording.source(Book.class));
        recording.put("controller", Recording.source(BookController.class));
        recording.put("solutionPerson", Recording.source(springlab.receivejson.buildit.Person.class));
        recording.put("solution", Recording.source(PeopleController.class));
        recording.put("solutionBody", PERSON);
        Recording.save("receive-json", recording);
    }

    private static final String PERSON = "{\"name\":\"Ada\",\"age\":36}";

    /** "Now build it": the body in the lesson greets the person. */
    @Test
    void theSolutionGreetsWhoWasSent() throws Exception {
        try (var app = Web.start(App.class, PeopleController.class)) {
            var response = Web.post(app, "/people", JSON, PERSON);

            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.body()).isEqualTo("Hello, Ada, age 36");
        }
    }

    private static Exchange send(ConfigurableApplicationContext app, String name, String contentType, String body)
            throws Exception {
        var response = Web.post(app, "/books", contentType, body);
        return new Exchange(
                name, contentType, body, response.statusCode(), response.statusCode() == 200 ? response.body() : null);
    }
}
