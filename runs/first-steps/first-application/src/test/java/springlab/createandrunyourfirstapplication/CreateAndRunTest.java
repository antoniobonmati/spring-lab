package springlab.createandrunyourfirstapplication;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.tomcat.TomcatWebServer;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.Recording;
import springlab.createandrunyourfirstapplication.buildit.HelloController;

/** Runs the new project for real, with and without its controller, and records both answers. */
class CreateAndRunTest {

    /** What a browser got: the status and the lines of text on the page. */
    record Page(int status, List<String> lines) {}

    private static final String BROWSER = "text/html";

    @Test
    void recordsWhatTheNewProjectAnswersBeforeAndAfterTheController() throws Exception {
        Page newProject;
        try (var app = start(springlab.createandrunyourfirstapplication.newproject.HelloApplication::main)) {
            // main has returned, and the program still answers, from a server inside it.
            assertThat(app.isRunning()).isTrue();
            assertThat(((WebServerApplicationContext) app).getWebServer()).isInstanceOf(TomcatWebServer.class);

            newProject = page(open(app, "/", BROWSER));

            // A program that is not a browser gets the same answer as data.
            var data = open(app, "/", "*/*");
            assertThat(data.statusCode()).isEqualTo(404);
            assertThat(data.headers().firstValue("Content-Type")).hasValue("application/json");
        }
        assertThat(newProject.status()).isEqualTo(404);
        assertThat(newProject.lines())
                .containsExactly(
                        "Whitelabel Error Page",
                        "This application has no explicit mapping for /error, so you are seeing this as a fallback.",
                        "There was an unexpected error (type=Not Found, status=404).");

        Page withController;
        try (var app = start(springlab.createandrunyourfirstapplication.hello.HelloApplication::main)) {
            withController = page(open(app, "/hello", BROWSER));
            // Only the address that was written answers.
            assertThat(open(app, "/", BROWSER).statusCode()).isEqualTo(404);
        }
        assertThat(withController).isEqualTo(new Page(200, List.of("Hello!")));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("newProject", newProject);
        recording.put("withController", withController);
        recording.put("application", Recording.source(
                springlab.createandrunyourfirstapplication.hello.HelloApplication.class));
        recording.put("controller", Recording.source(
                springlab.createandrunyourfirstapplication.hello.HelloController.class));
        recording.put("solution", Recording.source(HelloController.class));
        Recording.save("create-and-run-your-first-application", recording);
    }

    @Test
    void aNewProjectListensOnPort8080() {
        assertThat(new TomcatServletWebServerFactory().getPort()).isEqualTo(8080);
    }

    /** "Now build it": /bye answers, and /hello still does. */
    @Test
    void theSolutionAnswersAtBothAddresses() throws Exception {
        var application = new SpringApplicationBuilder(
                springlab.createandrunyourfirstapplication.newproject.HelloApplication.class,
                HelloController.class);
        try (var app = application.run("--server.address=127.0.0.1", "--server.port=0")) {
            assertThat(page(open(app, "/bye", BROWSER))).isEqualTo(new Page(200, List.of("Bye!")));
            assertThat(page(open(app, "/hello", BROWSER))).isEqualTo(new Page(200, List.of("Hello!")));
        }
    }

    private interface Main {
        void run(String[] args);
    }

    private static ConfigurableApplicationContext start(Main main) {
        return SpringApplication.from(main::run).run("--server.address=127.0.0.1", "--server.port=0").getApplicationContext();
    }

    private static HttpResponse<String> open(ConfigurableApplicationContext app, String path, String accept)
            throws Exception {
        var address = URI.create(
                "http://127.0.0.1:" + app.getEnvironment().getProperty("local.server.port") + path);
        try (var http = HttpClient.newHttpClient()) {
            var request = HttpRequest.newBuilder(address).header("Accept", accept).build();
            return http.send(request, HttpResponse.BodyHandlers.ofString());
        }
    }

    /** The visible text of the answer, without the line that shows the time. */
    private static Page page(HttpResponse<String> response) {
        String timeless = response.body().replaceAll("<div id='created'>.*?</div>", "");
        var lines = Pattern.compile("<[^>]+>").splitAsStream(timeless).filter(line -> !line.isBlank()).toList();
        return new Page(response.statusCode(), lines);
    }
}
