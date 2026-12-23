package springlab.readytorun.isithealthy;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.testcontainers.postgresql.PostgreSQLContainer;
import springlab.Recording;
import springlab.readytorun.isithealthy.shop.ShopApp;
import tools.jackson.databind.json.JsonMapper;

/**
 * Asks one application three health addresses while its database runs and after it has stopped,
 * with readiness as Spring Boot sets it and with the database added to it.
 */
class IsItHealthyTest {

    private static final String WITH_DATABASE =
            "--spring.config.additional-location=classpath:isithealthy/database.properties";

    /** One address and what it answered. */
    record Answer(String path, int status, String health) {}

    record Run(List<Answer> running, List<Answer> stopped) {}

    @TempDir
    Path folder;

    @Test
    void recordsWhatEachAddressAnswers() throws Exception {
        Run usual = run();
        Run withDatabase = run(WITH_DATABASE);

        var allUp = List.of(
                new Answer("/actuator/health", 200, "UP"),
                new Answer("/actuator/health/readiness", 200, "UP"),
                new Answer("/actuator/health/liveness", 200, "UP"));
        assertThat(usual.running()).isEqualTo(allUp);
        assertThat(withDatabase.running()).isEqualTo(allUp);
        assertThat(usual.stopped()).containsExactly(
                new Answer("/actuator/health", 503, "DOWN"), allUp.get(1), allUp.get(2));
        assertThat(withDatabase.stopped()).containsExactly(
                new Answer("/actuator/health", 503, "DOWN"),
                new Answer("/actuator/health/readiness", 503, "DOWN"),
                allUp.get(2));

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("usual", usual);
        runs.put("withDatabase", withDatabase);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("properties", properties("database"));
        recording.put("solution", Recording.source(
                springlab.readytorun.isithealthy.buildit.UploadsHealthIndicator.class));
        recording.put("solutionProperties", properties("uploads"));
        Recording.save("is-it-healthy", recording);
    }

    private static String properties(String name) throws IOException {
        return Files.readString(Path.of("src/main/resources/isithealthy", name + ".properties"))
                .strip();
    }

    /** "Now build it": without the folder the application is not ready, and still alive. */
    @Test
    void theSolutionSaysNotReadyWhileTheFolderIsMissing() throws Exception {
        var uploads = folder.resolve("uploads");
        try (var app = new SpringApplicationBuilder(
                springlab.readytorun.isithealthy.buildit.ShopApp.class)
                .run("--server.address=127.0.0.1", "--server.port=0",
                        "--spring.config.additional-location=classpath:isithealthy/uploads.properties",
                        "--uploads.folder=" + uploads)) {
            assertThat(Http.get(app, "/actuator/health/readiness").statusCode()).isEqualTo(503);
            assertThat(Http.get(app, "/actuator/health/liveness").statusCode()).isEqualTo(200);
            Files.createDirectory(uploads);
            assertThat(Http.get(app, "/actuator/health/readiness").statusCode()).isEqualTo(200);
        }
    }

    static ConfigurableApplicationContext start(PostgreSQLContainer database, String... more) {
        List<String> settings = new ArrayList<>(List.of(
                "--server.address=127.0.0.1",
                "--server.port=0",
                "--spring.datasource.url=" + database.getJdbcUrl(),
                "--spring.datasource.username=" + database.getUsername(),
                "--spring.datasource.password=" + database.getPassword(),
                // Without this a health check waits 30 seconds for a database that is gone.
                "--spring.datasource.hikari.connection-timeout=1000"));
        settings.addAll(List.of(more));
        return new SpringApplicationBuilder(ShopApp.class).run(settings.toArray(String[]::new));
    }

    private static Run run(String... settings) {
        try (var database = new PostgreSQLContainer("postgres:17.12-alpine")) {
            database.start();
            try (var app = start(database, settings)) {
                List<Answer> running = ask(app);
                database.stop();
                return new Run(running, ask(app));
            }
        }
    }

    private static List<Answer> ask(ConfigurableApplicationContext app) {
        return List.of("/actuator/health", "/actuator/health/readiness", "/actuator/health/liveness")
                .stream()
                .map(path -> {
                    var response = Http.get(app, path);
                    String health = JsonMapper.shared()
                            .readTree(response.body()).get("status").asString();
                    return new Answer(path, response.statusCode(), health);
                })
                .toList();
    }
}
