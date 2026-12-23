package springlab.rejectanemptyname;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.Recording;
import springlab.Web;
import springlab.rejectanemptyname.buildit.BookController;
import springlab.rejectanemptyname.buildit.NewBook;

/** Sends four names to a controller without @Valid and to one with it. */
class RejectAnEmptyNameTest {

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class App {}

    /** "answer" is the text of a success. */
    record Exchange(boolean valid, String name, String body, int status, String answer) {}

    private static final String JSON = "application/json";
    private static final String EMMA = "{\"title\":\"Emma\",\"pages\":474}";

    @Test
    void recordsWhatEachNameGets() throws Exception {
        List<Exchange> exchanges = new ArrayList<>();
        try (var app = Web.start(App.class, springlab.rejectanemptyname.unchecked.GuestController.class)) {
            sendNames(app, false, exchanges);
        }
        try (var app = Web.start(App.class, springlab.rejectanemptyname.checked.GuestController.class)) {
            sendNames(app, true, exchanges);
        }

        assertThat(exchanges)
                .extracting(Exchange::valid, Exchange::name, Exchange::status, Exchange::answer)
                .containsExactly(
                        tuple(false, "empty", 200, "Welcome, !"),
                        tuple(false, "spaces", 200, "Welcome,    !"),
                        tuple(false, "missing", 200, "Welcome, null!"),
                        tuple(false, "ada", 200, "Welcome, Ada!"),
                        tuple(true, "empty", 400, null),
                        tuple(true, "spaces", 400, null),
                        tuple(true, "missing", 400, null),
                        tuple(true, "ada", 200, "Welcome, Ada!"));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("exchanges", exchanges);
        recording.put("starter", dependency("spring-boot-starter-validation"));
        recording.put("guest", Recording.source(Guest.class));
        recording.put("unchecked", Recording.source(springlab.rejectanemptyname.unchecked.GuestController.class));
        recording.put("checked", Recording.source(springlab.rejectanemptyname.checked.GuestController.class));
        recording.put("solutionBook", Recording.source(NewBook.class));
        recording.put("solution", Recording.source(BookController.class));
        Recording.save("reject-an-empty-name", recording);
    }

    /** "Now build it": an empty title is refused and a real one is added. */
    @Test
    void theSolutionRefusesAnEmptyTitle() throws Exception {
        try (var app = Web.start(App.class, BookController.class)) {
            assertThat(Web.post(app, "/books", JSON, "{\"title\":\"\",\"pages\":474}").statusCode())
                    .isEqualTo(400);

            var added = Web.post(app, "/books", JSON, EMMA);
            assertThat(added.statusCode()).isEqualTo(200);
            assertThat(added.body()).isEqualTo("Added Emma");
        }
    }

    private static void sendNames(ConfigurableApplicationContext app, boolean valid, List<Exchange> exchanges)
            throws Exception {
        exchanges.add(send(app, valid, "empty", "{\"name\":\"\"}"));
        exchanges.add(send(app, valid, "spaces", "{\"name\":\"   \"}"));
        exchanges.add(send(app, valid, "missing", "{}"));
        exchanges.add(send(app, valid, "ada", "{\"name\":\"Ada\"}"));
    }

    private static Exchange send(ConfigurableApplicationContext app, boolean valid, String name, String body)
            throws Exception {
        var response = Web.post(app, "/guests", JSON, body);
        return new Exchange(
                valid, name, body, response.statusCode(), response.statusCode() == 200 ? response.body() : null);
    }

    /** One dependency as this module's pom.xml writes it, moved to the left margin. */
    private static String dependency(String artifactId) throws IOException {
        var match = Pattern.compile("(?m)^\\t*<dependency>(?:(?!</dependency>)[\\s\\S])*?<artifactId>" + artifactId
                        + "</artifactId>[\\s\\S]*?</dependency>")
                .matcher(Files.readString(Path.of("pom.xml")));
        assertThat(match.find()).isTrue();
        return match.group().stripIndent().replace("\t", "    ");
    }
}
