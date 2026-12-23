package springlab.whatmaycallwhat;

import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.Recording;

/** Two shortcuts past the service, each checked by an endpoint test and by two rules. */
class WhatMayCallWhatTest {

    /** What the endpoint answers, and what each rule finds wrong with the code. */
    record Run(int status, String body, List<String> notFromTheWeb,
            List<String> onlyFromServices) {}

    @Test
    void recordsWhoNoticesTheShortcut() throws Exception {
        Run direct = run("direct", springlab.whatmaycallwhat.direct.ShopApp.class);
        Run helper = run("helper", springlab.whatmaycallwhat.helper.ShopApp.class);

        // What the usual test of the endpoint asks: a search for Dune finds Dune. Both pass it.
        for (Run run : List.of(direct, helper)) {
            assertThat(run.status()).isEqualTo(200);
            assertThat(run.body()).contains("\"Dune\"").contains("unfinished draft");
        }
        assertThat(direct.notFromTheWeb()).isNotEmpty();
        assertThat(direct.onlyFromServices()).isNotEmpty();
        assertThat(helper.notFromTheWeb()).isEmpty();
        assertThat(helper.onlyFromServices()).isNotEmpty()
                .allMatch(violation -> violation.contains("BookFinder"));

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("direct", direct);
        runs.put("helper", helper);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("request", "GET /books?title=Dune");
        recording.put("runs", runs);
        recording.put("directController",
                Recording.source(springlab.whatmaycallwhat.direct.web.BookController.class));
        recording.put("helperController",
                Recording.source(springlab.whatmaycallwhat.helper.web.BookController.class));
        recording.put("finder", Recording.source(springlab.whatmaycallwhat.helper.util.BookFinder.class));
        recording.put("service", Recording.source(springlab.whatmaycallwhat.service.BookService.class));
        recording.put("notFromTheWeb", Recording.source(NotFromTheWeb.class));
        recording.put("onlyFromServices", Recording.source(OnlyFromServices.class));
        recording.put("architectureTest", sourceOfTheSolution());
        String archunit = ArchRule.class.getPackage().getImplementationVersion();
        assertThat(archunit).isNotNull();
        recording.put("archunit", "com.tngtech.archunit:archunit:" + archunit);
        Recording.save("what-may-call-what", recording);
    }

    private static Run run(String variant, Class<?> application) throws Exception {
        try (var app = new SpringApplicationBuilder(application)
                        .run("--server.address=127.0.0.1", "--server.port=0");
                var http = HttpClient.newHttpClient()) {
            var url = URI.create("http://127.0.0.1:"
                    + app.getEnvironment().getProperty("local.server.port")
                    + "/books?title=Dune");
            var response = http.send(HttpRequest.newBuilder(url).build(),
                    HttpResponse.BodyHandlers.ofString());
            return new Run(response.statusCode(), response.body(),
                    violations(NotFromTheWeb.RULE, variant),
                    violations(OnlyFromServices.RULE, variant));
        }
    }

    /** What the rule finds in one variant and the layers both share, without long names. */
    static List<String> violations(ArchRule rule, String variant) {
        var classes = new ClassFileImporter().importPackages(
                "springlab.whatmaycallwhat." + variant, "springlab.whatmaycallwhat.service", "springlab.whatmaycallwhat.data");
        return rule.evaluate(classes).getFailureReport().getDetails().stream()
                .map(line -> line.replace("springlab.whatmaycallwhat." + variant + ".", "")
                        .replace("springlab.whatmaycallwhat.", ""))
                .sorted()
                .toList();
    }

    /** The solution is a test itself, so it lives with the tests. */
    private static String sourceOfTheSolution() throws java.io.IOException {
        return java.nio.file.Files.readAllLines(java.nio.file.Path.of(
                        "src/test/java/springlab/whatmaycallwhat/buildit/ArchitectureTest.java"))
                .stream()
                .filter(line -> !line.startsWith("package ") && !line.startsWith("import "))
                .collect(java.util.stream.Collectors.joining("\n"))
                .strip();
    }
}
