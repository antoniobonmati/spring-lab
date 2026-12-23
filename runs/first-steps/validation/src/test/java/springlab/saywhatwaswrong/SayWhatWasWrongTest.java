package springlab.saywhatwaswrong;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Valid;
import java.util.ArrayList;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import springlab.Recording;
import springlab.Web;
import springlab.saywhatwaswrong.buildit.BookController;
import springlab.saywhatwaswrong.buildit.NewBook;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** Sends one body that breaks two rules to three versions of the program. */
@ExtendWith(OutputCaptureExtension.class)
class SayWhatWasWrongTest {

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class App {}

    record Exchange(String version, int status, String contentType, String body) {}

    private static final String JSON = "application/json";
    private static final String WRONG = "{\"name\":\"\",\"age\":12}";
    private static final String SETTING = "spring.mvc.problemdetails.enabled=true";

    /** English messages whatever the computer speaks. */
    private static final List<String> ENGLISH =
            List.of("--spring.web.locale=en", "--spring.web.locale-resolver=fixed");

    @Test
    void recordsWhatEachVersionTellsTheClient(CapturedOutput output) throws Exception {
        List<Exchange> exchanges = new ArrayList<>();
        exchanges.add(send("plain", List.of(), MemberController.class));
        // The exception's message names the Java class and method.
        assertThat(output).contains("Validation failed for argument [0] in", "MemberController.join(");
        exchanges.add(send("problems", List.of("--" + SETTING), MemberController.class));
        exchanges.add(send("handler", List.of(), springlab.saywhatwaswrong.handled.MemberController.class));

        assertThat(exchanges)
                .containsExactly(
                        new Exchange(
                                "plain",
                                400,
                                "application/json",
                                "{\"timestamp\":\"…\",\"status\":400,\"error\":\"Bad Request\",\"path\":\"/members\"}"),
                        new Exchange(
                                "problems",
                                400,
                                "application/problem+json",
                                "{\"detail\":\"Invalid request content.\",\"status\":400,\"title\":\"Bad Request\"}"),
                        new Exchange(
                                "handler",
                                400,
                                "application/problem+json",
                                "{\"detail\":\"Some values are not allowed.\",\"status\":400,"
                                        + "\"title\":\"Bad Request\",\"errors\":{\"age\":\"must be greater than or equal to 16\","
                                        + "\"name\":\"must not be blank\"}}"));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("sent", WRONG);
        recording.put("exchanges", exchanges);
        recording.put("setting", SETTING);
        recording.put("member", Recording.source(Member.class));
        recording.put("controller", Recording.source(MemberController.class));
        recording.put("handled", Recording.source(springlab.saywhatwaswrong.handled.MemberController.class));
        recording.put("solutionBook", Recording.source(NewBook.class));
        recording.put("solution", Recording.source(BookController.class));
        Recording.save("say-what-was-wrong", recording);
    }

    /** "In depth": a body that is no JSON is another exception, which this handler does not answer. */
    @Test
    void theHandlerAnswersBrokenRulesOnly() throws Exception {
        try (var app = Web.start(App.class, springlab.saywhatwaswrong.handled.MemberController.class)) {
            var response = Web.post(app, "/members", JSON, "{\"name\":");

            assertThat(response.statusCode()).isEqualTo(400);
            assertThat(response.body()).contains("timestamp").doesNotContain("errors", "detail");
        }
    }

    @RestController
    static class Visitors {
        @PostMapping("/visitors")
        String visit(@Valid @RequestBody Member member) {
            return "Hello";
        }
    }

    /** "In depth": a handler inside a controller serves that controller only. */
    @Test
    void theHandlerServesItsOwnController() throws Exception {
        try (var app = Web.start(
                App.class, springlab.saywhatwaswrong.handled.MemberController.class, Visitors.class)) {
            assertThat(Web.post(app, "/members", JSON, WRONG).body()).contains("errors");
            assertThat(Web.post(app, "/visitors", JSON, WRONG).body()).contains("timestamp").doesNotContain("errors");
        }
    }

    /** "Now build it": both fields are named, the title in your own words. */
    @Test
    void theSolutionNamesEachBrokenField() throws Exception {
        try (var app = Web.start(ENGLISH, App.class, BookController.class)) {
            var response = Web.post(app, "/books", JSON, "{\"title\":\"\",\"pages\":0}");

            assertThat(response.statusCode()).isEqualTo(400);
            assertThat(response.headers().firstValue("Content-Type")).hasValue("application/problem+json");
            assertThat(response.body())
                    .contains("\"errors\":{\"pages\":\"must be greater than or equal to 1\","
                            + "\"title\":\"A book needs a title\"}");
            assertThat(Web.post(app, "/books", JSON, "{\"title\":\"Emma\",\"pages\":474}").body())
                    .isEqualTo("Added Emma");
        }
    }

    private static Exchange send(String version, List<String> settings, Class<?> controller) throws Exception {
        var arguments = new ArrayList<>(ENGLISH);
        arguments.addAll(settings);
        try (var app = Web.start(arguments, App.class, controller)) {
            var response = Web.post(app, "/members", JSON, WRONG);
            var body = (ObjectNode) JsonMapper.shared().readTree(response.body());
            if (body.has("timestamp")) {
                body.put("timestamp", "…"); // It changes on every run.
            }
            return new Exchange(
                    version,
                    response.statusCode(),
                    response.headers().firstValue("Content-Type").orElseThrow(),
                    body.toString());
        }
    }
}
