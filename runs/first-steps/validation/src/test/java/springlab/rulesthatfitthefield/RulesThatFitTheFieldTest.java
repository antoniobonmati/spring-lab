package springlab.rulesthatfitthefield;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import springlab.Recording;
import springlab.Web;
import springlab.rulesthatfitthefield.buildit.BookController;
import springlab.rulesthatfitthefield.buildit.NewBook;
import tools.jackson.databind.json.JsonMapper;

/** Sends four bodies to a record whose values may be left out, and to one whose values may not. */
@ExtendWith(OutputCaptureExtension.class)
class RulesThatFitTheFieldTest {

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class App {}

    record Broken(String field, String message) {}

    record Exchange(boolean required, String name, String body, int status, String answer, List<Broken> broken) {}

    private static final String JSON = "application/json";

    /** English messages whatever the computer speaks, and the broken rules listed in the response. */
    private static final List<String> SHOW_THE_RULES = List.of(
            "--spring.web.locale=en",
            "--spring.web.locale-resolver=fixed",
            "--spring.web.error.include-binding-errors=always");

    @Test
    void recordsWhatEachBodyBreaks() throws Exception {
        List<Exchange> exchanges = new ArrayList<>();
        try (var app = Web.start(SHOW_THE_RULES, App.class, springlab.rulesthatfitthefield.optional.MemberController.class)) {
            sendBodies(app, false, exchanges);
        }
        try (var app = Web.start(SHOW_THE_RULES, App.class, springlab.rulesthatfitthefield.required.MemberController.class)) {
            sendBodies(app, true, exchanges);
        }

        assertThat(exchanges)
                .extracting(Exchange::required, Exchange::name, Exchange::status, e -> e.broken().size())
                .containsExactly(
                        tuple(false, "nothing", 200, 0),
                        tuple(false, "blanks", 200, 0),
                        tuple(false, "wrong", 400, 3),
                        tuple(false, "good", 200, 0),
                        tuple(true, "nothing", 400, 3),
                        tuple(true, "blanks", 400, 2),
                        tuple(true, "wrong", 400, 3),
                        tuple(true, "good", 200, 0));
        assertThat(exchanges.getFirst().answer()).isEqualTo("Welcome, null!");
        assertThat(exchanges.get(2).broken())
                .containsExactly(
                        new Broken("age", "must be greater than or equal to 16"),
                        new Broken("email", "must be a well-formed email address"),
                        new Broken("name", "size must be between 2 and 30"));
        assertThat(exchanges.get(5).broken()).extracting(Broken::field).containsExactly("email", "name");

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("exchanges", exchanges);
        recording.put("optional", Recording.source(springlab.rulesthatfitthefield.optional.Member.class));
        recording.put("required", Recording.source(springlab.rulesthatfitthefield.required.Member.class));
        recording.put("controller", Recording.source(springlab.rulesthatfitthefield.optional.MemberController.class));
        recording.put("solutionBook", Recording.source(NewBook.class));
        recording.put("solution", Recording.source(BookController.class));
        Recording.save("rules-that-fit-the-field", recording);
    }

    record WithInt(@Min(16) int age) {}

    record MoreRules(@Positive Integer copies, @Past LocalDate born, @Pattern(regexp = "[0-9]{5}") String code) {}

    @RestController
    static class Others {
        @PostMapping("/int")
        String primitive(@Valid @RequestBody WithInt body) {
            return "ok";
        }

        @PostMapping("/more")
        String more(@Valid @RequestBody MoreRules body) {
            return "ok";
        }
    }

    /** "In depth": an int is refused before any rule, and more rules that also skip a missing value. */
    @Test
    void whatElseARuleCanDo(CapturedOutput output) throws Exception {
        try (var app = Web.start(App.class, Others.class)) {
            assertThat(status(app, "/int", "{}")).isEqualTo(400);
            assertThat(output).contains("HttpMessageNotReadableException", "into type `int`");

            assertThat(status(app, "/more", "{}")).isEqualTo(200);
            assertThat(status(app, "/more", "{\"copies\":1,\"born\":\"2000-01-31\",\"code\":\"28001\"}"))
                    .isEqualTo(200);
            assertThat(status(app, "/more", "{\"copies\":0}")).isEqualTo(400);
            assertThat(status(app, "/more", "{\"born\":\"2999-01-31\"}")).isEqualTo(400);
            assertThat(status(app, "/more", "{\"code\":\"2800A\"}")).isEqualTo(400);
        }
    }

    /** "Now build it": a title and pages that must be there, and must make sense. */
    @Test
    void theSolutionRefusesEachWrongBook() throws Exception {
        try (var app = Web.start(App.class, BookController.class)) {
            assertThat(status(app, "/books", "{}")).isEqualTo(400);
            assertThat(status(app, "/books", book("Emma", 0))).isEqualTo(400);
            assertThat(status(app, "/books", book("x".repeat(101), 474))).isEqualTo(400);
            assertThat(status(app, "/books", book("x".repeat(100), 1))).isEqualTo(200);
            assertThat(Web.post(app, "/books", JSON, book("Emma", 474)).body()).isEqualTo("Added Emma");
        }
    }

    private static String book(String title, int pages) {
        return "{\"title\":\"" + title + "\",\"pages\":" + pages + "}";
    }

    private static int status(ConfigurableApplicationContext app, String path, String body) throws Exception {
        return Web.post(app, path, JSON, body).statusCode();
    }

    private static void sendBodies(ConfigurableApplicationContext app, boolean required, List<Exchange> exchanges)
            throws Exception {
        exchanges.add(send(app, required, "nothing", "{}"));
        exchanges.add(send(app, required, "blanks", "{\"name\":\"  \",\"email\":\"\",\"age\":16}"));
        exchanges.add(send(app, required, "wrong", "{\"name\":\"A\",\"email\":\"ada\",\"age\":12}"));
        exchanges.add(send(app, required, "good", "{\"name\":\"Ada\",\"email\":\"ada@example.com\",\"age\":36}"));
    }

    private static Exchange send(ConfigurableApplicationContext app, boolean required, String name, String body)
            throws Exception {
        var response = Web.post(app, "/members", JSON, body);
        if (response.statusCode() == 200) {
            return new Exchange(required, name, body, 200, response.body(), List.of());
        }
        // The list has no fixed order, so it is sorted by field.
        var broken = JsonMapper.shared().readTree(response.body()).get("errors").valueStream()
                .map(error -> new Broken(
                        error.get("field").asString(), error.get("defaultMessage").asString()))
                .sorted(Comparator.comparing(Broken::field))
                .toList();
        return new Exchange(required, name, body, response.statusCode(), null, broken);
    }
}
