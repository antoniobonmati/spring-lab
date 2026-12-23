package springlab.testwhomayenter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import springlab.Recording;
import springlab.testing.VisitorTests;
import springlab.testing.VisitorTests.Result;

/**
 * Runs two tests of who may delete a book, on the rules as written and with the admin line removed,
 * and records what JUnit said and how far each of Ben's requests got.
 */
@ExtendWith(OutputCaptureExtension.class)
class TestWhoMayEnterTest {

    /** Where Ben's request ended: "csrf", "rule" or "method". */
    record Request(Result result, boolean token, int status, String stoppedAt) {}

    @Test
    void recordsWhatEachTestSaysAboutEachRule(CapturedOutput output) throws Exception {
        List<Request> kept = run("kept", output);
        List<Request> removed = run("removed", output);

        assertThat(kept).extracting(Request::stoppedAt).containsExactly("csrf", "rule");
        assertThat(removed).extracting(Request::stoppedAt).containsExactly("csrf", "method");
        assertThat(kept).extracting(request -> request.result().failure()).containsOnly("");
        // Without the rule, the test without a token still passes.
        assertThat(removed.get(0).result().failure()).isEmpty();
        assertThat(removed.get(1).result().failure()).contains("403").contains("204");

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("kept", kept);
        runs.put("removed", removed);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("test", Recording.source(test("kept.DeleteBookTest")));
        recording.put("keptRules", Recording.source(springlab.testwhomayenter.kept.SecurityRules.class));
        recording.put("removedRules",
                Recording.source(springlab.testwhomayenter.removed.SecurityRules.class));
        recording.put("controller",
                Recording.source(springlab.testwhomayenter.kept.BookController.class));
        recording.put("solutionTest", Recording.source(test("kept.solution.WhoMayDeleteTest")));
        Recording.save("test-who-may-enter", recording);
    }

    /** "Now build it": nobody gets 401, Ben 403 and Ana 204. */
    @Test
    void theSolutionsTestsPass() throws Exception {
        assertThat(VisitorTests.run(test("kept.solution.WhoMayDeleteTest")))
                .hasSize(3)
                .allSatisfy(result -> assertThat(result.failure()).isEmpty());
    }

    /** The visitor's test classes are not public, as JUnit tests usually are not. */
    private static Class<?> test(String name) throws ClassNotFoundException {
        return Class.forName("springlab.testwhomayenter." + name);
    }

    private static List<Request> run(String rules, CapturedOutput output) throws Exception {
        Map<String, Result> results = new LinkedHashMap<>();
        VisitorTests.run(test(rules + ".DeleteBookTest"))
                .forEach(result -> results.put(result.test(), result));
        assertThat(results).containsOnlyKeys("benMayNotDelete", "benMayNotDeleteWithAToken");
        return List.of(
                request(rules, false, results.get("benMayNotDelete"), output),
                request(rules, true, results.get("benMayNotDeleteWithAToken"), output));
    }

    /** The same request as the test sends, watching which part of Spring Security answered. */
    private static Request request(
            String rules, boolean token, Result result, CapturedOutput output) throws Exception {
        try (var app = new SpringApplicationBuilder(test(rules + ".LibraryApplication"))
                .web(WebApplicationType.SERVLET)
                .run("--server.address=127.0.0.1", "--server.port=0",
                        "--logging.level.org.springframework.security.web.csrf=DEBUG")) {
            var mvc = MockMvcTester.create(MockMvcBuilders
                    .webAppContextSetup((WebApplicationContext) app)
                    .apply(SecurityMockMvcConfigurers.springSecurity())
                    .build());
            var delete = mvc.delete().uri("/books/1").with(user("ben").roles("USER"));
            int before = output.getOut().length();
            int status = (token ? delete.with(csrf()) : delete).exchange().getResponse().getStatus();
            boolean noToken = output.getOut().substring(before).contains("Invalid CSRF token");
            String stoppedAt = noToken ? "csrf" : status == 403 ? "rule" : "method";
            return new Request(result, token, status, stoppedAt);
        }
    }
}
