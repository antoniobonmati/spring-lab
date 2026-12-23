package springlab.oneclassonejob;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import springlab.Recording;

/** Runs the greeting as one class and as two, and records both. */
class OneJobTest {

    record Version(String controller, String answer) {}

    @Test
    void recordsTheSameAnswerBeforeAndAfterTheSplit() throws Exception {
        Version together;
        try (var app = start(SpringApplication.from(springlab.oneclassonejob.together.HelloApplication::main))) {
            together = new Version(
                    Recording.source(springlab.oneclassonejob.together.HelloController.class), hello(app));
        }

        Class<?> greeter = Class.forName("springlab.oneclassonejob.split.Greeter");
        Version split;
        try (var app = start(SpringApplication.from(springlab.oneclassonejob.split.HelloApplication::main))) {
            split = new Version(
                    Recording.source(springlab.oneclassonejob.split.HelloController.class), hello(app));
            // Spring holds no Greeter: the controller made its own.
            assertThat(app.getBeanNamesForType(greeter)).isEmpty();
        }

        assertThat(together.answer()).isEqualTo("Hello, Ada and Grace!");
        assertThat(split.answer()).isEqualTo(together.answer());
        assertThat(Recording.source(greeter)).doesNotContain("@");
        assertThat(Files.readString(Path.of("src/main/java/springlab/oneclassonejob/split/Greeter.java")))
                .doesNotContain("springframework");

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("together", together);
        recording.put("split", split);
        recording.put("greeter", Recording.source(greeter));
        recording.put("guestList", Recording.source(springlab.oneclassonejob.buildit.GuestList.class));
        recording.put("solution", Recording.source(springlab.oneclassonejob.buildit.HelloController.class));
        Recording.save("one-class-one-job", recording);
    }

    @RestController
    static class SecondHello {
        @GetMapping("/hello")
        String hello() {
            return "Hi!";
        }
    }

    /** "In depth": two methods cannot own one address. */
    @Test
    void theApplicationDoesNotStartWithTwoMethodsForOneAddress() {
        var app = new SpringApplicationBuilder(
                springlab.oneclassonejob.together.HelloApplication.class, SecondHello.class);
        assertThatThrownBy(() -> app.run("--server.port=0"))
                .hasStackTraceContaining("Ambiguous mapping");
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class Web {}

    /** "Now build it": the same answer, with the names in a class of their own. */
    @Test
    void theSolutionAnswersTheSameWithThreeClasses() throws Exception {
        var builder = new SpringApplicationBuilder(Web.class, springlab.oneclassonejob.buildit.HelloController.class);
        try (var app = builder.run("--server.address=127.0.0.1", "--server.port=0")) {
            assertThat(hello(app)).isEqualTo("Hello, Ada and Grace!");
        }
    }

    private static ConfigurableApplicationContext start(SpringApplication.Augmented main) {
        return main.run("--server.address=127.0.0.1", "--server.port=0").getApplicationContext();
    }

    private static String hello(ConfigurableApplicationContext app) throws Exception {
        var address = URI.create(
                "http://127.0.0.1:" + app.getEnvironment().getProperty("local.server.port") + "/hello");
        try (var http = HttpClient.newHttpClient()) {
            var response = http.send(HttpRequest.newBuilder(address).build(), HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).isEqualTo(200);
            return response.body();
        }
    }
}
