package springlab.writeyourownstarter;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.NoUniqueBeanDefinitionException;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.autoconfigure.condition.ConditionEvaluationReport;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.NestedExceptionUtils;
import springlab.Recording;
import springlab.greeting.Greeter;

/**
 * Starts an application on the starter, listed by the jar or imported by hand, with and without a
 * Greeter of its own. The "listed" starts are the "Now build it" solution, without and with yours.
 */
class WriteYourOwnStarterTest {

    /** What the starter's condition found, and the Greeter beans in the order Spring registered them. */
    record Run(List<String> greeters, boolean starterMatched, String report, String answer, String error) {}

    @Test
    void recordsWhoseGreeterAnswers() throws Exception {
        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("listed-none", run(App.class));
        runs.put("listed-own", run(AppWithGreeter.class));
        runs.put("imported-none", run(ImportingApp.class));
        runs.put("imported-own", run(ImportingAppWithGreeter.class));

        assertThat(runs.get("listed-none").answer()).isEqualTo("Hello");
        assertThat(runs.get("imported-none").answer()).isEqualTo("Hello");
        // Listed in the jar: your bean is registered first, and the starter steps back.
        assertThat(runs.get("listed-own").answer()).isEqualTo("Bonjour");
        assertThat(runs.get("listed-own").greeters()).containsExactly("frenchGreeter");
        assertThat(runs.get("listed-own").starterMatched()).isFalse();
        // Imported by hand: the starter looks before your bean is there.
        assertThat(runs.get("imported-own").answer()).isNull();
        assertThat(runs.get("imported-own").greeters()).containsExactly("starterGreeter", "frenchGreeter");
        assertThat(runs.get("imported-own").starterMatched()).isTrue();
        assertThat(runs.get("imported-own").error()).contains("starterGreeter", "frenchGreeter");

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("greeter", starter("java/springlab/greeting/Greeter.java"));
        recording.put("autoConfiguration", starter("java/springlab/greeting/GreetingAutoConfiguration.java"));
        recording.put("imports", starter(
                "resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports"));
        Map<String, String> apps = new LinkedHashMap<>();
        apps.put("listed-none", Recording.source(App.class));
        apps.put("listed-own", Recording.source(AppWithGreeter.class));
        apps.put("imported-none", Recording.source(ImportingApp.class));
        apps.put("imported-own", Recording.source(ImportingAppWithGreeter.class));
        recording.put("apps", apps);
        recording.put("controller", Recording.source(HelloController.class));
        Recording.save("write-your-own-starter", recording);
    }

    /** A file of the starter's module, without package and imports. */
    private static String starter(String file) throws IOException {
        return Files.readAllLines(Path.of("../greeting-starter/src/main", file)).stream()
                .filter(line -> !line.startsWith("package ") && !line.startsWith("import "))
                .collect(Collectors.joining("\n"))
                .strip();
    }

    private static Run run(Class<?> application) throws Exception {
        String[] greeters = new String[1];
        ConditionEvaluationReport[] report = new ConditionEvaluationReport[1];
        // Looked at once every bean definition is registered, whether or not the start succeeds.
        ApplicationContextInitializer<ConfigurableApplicationContext> watch =
                context -> context.addBeanFactoryPostProcessor(factory -> {
                    greeters[0] = String.join(",", factory.getBeanNamesForType(Greeter.class, true, false));
                    report[0] = ConditionEvaluationReport.get(factory);
                });
        var app = new SpringApplicationBuilder(application, HelloController.class).initializers(watch);
        String answer = null;
        String error = null;
        try (var context = app.run("--server.address=127.0.0.1", "--server.port=0");
                var http = HttpClient.newHttpClient()) {
            var get = HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                            + context.getEnvironment().getProperty("local.server.port") + "/hello"))
                    .build();
            answer = http.send(get, HttpResponse.BodyHandlers.ofString()).body();
        } catch (RuntimeException failure) {
            Throwable cause = NestedExceptionUtils.getMostSpecificCause(failure);
            assertThat(cause).isInstanceOf(NoUniqueBeanDefinitionException.class);
            error = cause.getMessage();
        }
        var outcome = report[0].getConditionAndOutcomesBySource().entrySet().stream()
                .filter(entry -> entry.getKey().endsWith("GreetingAutoConfiguration#starterGreeter"))
                .flatMap(entry -> entry.getValue().stream())
                .findFirst()
                .orElseThrow()
                .getOutcome();
        return new Run(Arrays.asList(greeters[0].split(",")), outcome.isMatch(), outcome.getMessage(), answer, error);
    }
}
