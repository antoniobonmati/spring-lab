package springlab.wheresecretsdonotgo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringBootVersion;
import springlab.Recording;
import springlab.WithResources;
import springlab.wheresecretsdonotgo.app.PaymentController;
import springlab.wheresecretsdonotgo.app.ShopApplication;
import springlab.wheresecretsdonotgo.app.ShopSettings;
import springlab.wheresecretsdonotgo.buildit.LibraryApplication;
import springlab.wheresecretsdonotgo.buildit.LibrarySettings;

/**
 * Starts the shop as a new process, with real environment variables, and records which key it used.
 * Every key here is made up.
 */
class WhereSecretsDoNotGoTest {

    /** "answer" is what /payments said, "problem" why nothing started. */
    record Start(boolean line, String variable, String answer, String problem) {}

    private static final String LINE = "shop.payment-key=change-me";
    private static final String VALUE = "change-me-on-the-server";
    private static final String PLACEHOLDER = "Not ready: the key is still the placeholder";
    private static final String READY = "Ready to take payments";

    @Test
    void recordsWhichKeyEachStartUses(@TempDir Path resources) throws Exception {
        Path file = resources.resolve("application.properties");
        List<Start> starts = new ArrayList<>();
        for (boolean line : List.of(true, false)) {
            Files.writeString(file, line ? LINE : "");
            for (String variable : List.of("", "SHOP_PAYMENTKEY", "PAYMENT_KEY")) {
                starts.add(start(resources, line, variable));
            }
        }

        String blank = "shop.paymentKey must not be blank";
        assertThat(starts)
                .extracting(Start::line, Start::variable, Start::answer, Start::problem)
                .containsExactly(
                        tuple(true, "", PLACEHOLDER, null),
                        tuple(true, "SHOP_PAYMENTKEY", READY, null),
                        tuple(true, "PAYMENT_KEY", PLACEHOLDER, null),
                        tuple(false, "", null, blank),
                        tuple(false, "SHOP_PAYMENTKEY", READY, null),
                        tuple(false, "PAYMENT_KEY", null, blank));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("line", LINE);
        recording.put("value", VALUE);
        recording.put("starts", starts);
        recording.put("settings", Recording.source(ShopSettings.class));
        recording.put("controller", Recording.source(PaymentController.class));
        recording.put("solution", Recording.source(LibrarySettings.class));
        recording.put("solutionApplication", Recording.source(LibraryApplication.class));
        Recording.save("where-secrets-do-not-go", recording);
    }

    /** "In depth": a ${...} in the file that nothing fills stays as text, and passes @NotBlank. */
    @Test
    void anUnfilledPlaceholderStaysAsText(@TempDir Path resources) throws Exception {
        Files.writeString(resources.resolve("application.properties"), "shop.payment-key=${PAYMENT_KEY}");
        try (var app = WithResources.start(resources, ShopApplication.class)) {
            assertThat(app.getBean(ShopSettings.class).paymentKey()).isEqualTo("${PAYMENT_KEY}");
        }
    }

    /** "In depth": the name with an underscore for the dash is read too. */
    @Test
    void anUnderscoreForTheDashWorksToo(@TempDir Path resources) throws Exception {
        Files.writeString(resources.resolve("application.properties"), LINE);

        assertThat(start(resources, true, "SHOP_PAYMENT_KEY").answer()).isEqualTo(READY);
    }

    /** "Now build it": no start without the variable, and a start with it. */
    @Test
    void theSolutionNeedsItsVariable(@TempDir Path resources) throws Exception {
        try (var without = run(resources, LibraryApplication.class, Map.of())) {
            assertThat(without.log())
                    .contains("APPLICATION FAILED TO START", "library.apiKey", "must not be blank");
        }
        try (var with = run(resources, LibraryApplication.class, Map.of("LIBRARY_APIKEY", "change-me"))) {
            assertThat(with.log()).contains("Started LibraryApplication in ");
        }
    }

    private static Start start(Path resources, boolean line, String variable) throws Exception {
        Map<String, String> variables = variable.isEmpty() ? Map.of() : Map.of(variable, VALUE);
        try (var program = run(resources, ShopApplication.class, variables)) {
            var port = Pattern.compile("Tomcat started on port (\\d+)").matcher(program.log());
            if (program.log().contains("Started ShopApplication in ") && port.find()) {
                return new Start(line, variable, get(port.group(1), "/payments"), null);
            }
            var report = Pattern.compile("Property: (\\S+)\\R[\\s\\S]*?Reason: (.+?)\\R")
                    .matcher(program.log());
            assertThat(report.find()).as(program.log()).isTrue();
            return new Start(line, variable, null, report.group(1) + " " + report.group(2));
        }
    }

    /** A program in its own Java process, and what it printed while starting. */
    record Program(Process process, String log) implements AutoCloseable {

        @Override
        public void close() throws InterruptedException {
            process.destroy();
            process.waitFor();
        }
    }

    /**
     * Runs main with the folder as its src/main/resources and with these environment variables.
     * Returns once it has started, or once it has ended.
     */
    private static Program run(Path resources, Class<?> application, Map<String, String> variables)
            throws IOException {
        var builder = new ProcessBuilder(
                        Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                        "-Duser.language=en",
                        "-cp",
                        resources + File.pathSeparator + System.getProperty("java.class.path"),
                        application.getName(),
                        "--server.address=127.0.0.1",
                        "--server.port=0",
                        "--spring.output.ansi.enabled=never")
                .redirectErrorStream(true);
        // Only the variables of this start, whatever the computer has.
        builder.environment().keySet().removeIf(name -> name.startsWith("SHOP_")
                || name.startsWith("PAYMENT_")
                || name.startsWith("LIBRARY_")
                || name.startsWith("SPRING_"));
        builder.environment().putAll(variables);
        var process = builder.start();
        var log = new StringBuilder();
        var output = process.inputReader();
        for (String line = output.readLine(); line != null; line = output.readLine()) {
            log.append(line).append('\n');
            if (line.contains("Started " + application.getSimpleName() + " in ")) {
                break;
            }
        }
        return new Program(process, log.toString());
    }

    private static String get(String port, String path) throws Exception {
        var address = URI.create("http://127.0.0.1:" + port + path);
        try (var http = HttpClient.newHttpClient()) {
            return http.send(HttpRequest.newBuilder(address).build(), HttpResponse.BodyHandlers.ofString())
                    .body();
        }
    }
}
