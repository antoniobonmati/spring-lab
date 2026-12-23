package springlab.answeraget;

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
import springlab.Recording;
import springlab.Web;
import springlab.answeraget.buildit.MenuController;
import springlab.answeraget.hello.HelloApplication;
import springlab.answeraget.hello.HelloController;

/** Sends one method's address five requests and records what each got back. */
class AnswerAGetTest {

    /** "allow" lists the methods the address takes, when Spring says so. "body" is a success's text. */
    record Exchange(String method, String path, int status, String allow, String body) {}

    @Test
    void recordsWhatOneGetMappingAnswers() throws Exception {
        List<Exchange> exchanges = new ArrayList<>();
        try (var app = Web.start(HelloApplication.class)) {
            for (String request : List.of(
                    "GET /hello", "POST /hello", "DELETE /hello", "GET /hello/", "GET /Hello")) {
                var parts = request.split(" ");
                exchanges.add(exchange(app, parts[0], parts[1]));
            }
        }
        assertThat(exchanges)
                .containsExactly(
                        new Exchange("GET", "/hello", 200, null, "Hello!"),
                        new Exchange("POST", "/hello", 405, "GET", null),
                        new Exchange("DELETE", "/hello", 405, "GET", null),
                        new Exchange("GET", "/hello/", 404, null, null),
                        new Exchange("GET", "/Hello", 404, null, null));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("exchanges", exchanges);
        recording.put("controller", Recording.source(HelloController.class));
        recording.put("solution", Recording.source(MenuController.class));
        Recording.save("answer-a-get", recording);
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class App {}

    /** "Now build it": GET reads the menu, POST is refused. */
    @Test
    void theSolutionAnswersGetAndRefusesPost() throws Exception {
        try (var app = Web.start(App.class, MenuController.class)) {
            assertThat(exchange(app, "GET", "/menu")).isEqualTo(new Exchange("GET", "/menu", 200, null, "Soup and bread"));
            assertThat(exchange(app, "POST", "/menu").status()).isEqualTo(405);
        }
    }

    private static Exchange exchange(ConfigurableApplicationContext app, String method, String path)
            throws Exception {
        var response = Web.send(app, method, path);
        return new Exchange(
                method,
                path,
                response.statusCode(),
                response.headers().firstValue("Allow").orElse(null),
                response.statusCode() == 200 ? response.body() : null);
    }
}
