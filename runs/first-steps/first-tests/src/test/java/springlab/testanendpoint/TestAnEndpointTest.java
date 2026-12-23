package springlab.testanendpoint;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import springlab.Recording;
import springlab.VisitorTests;
import springlab.VisitorTests.Result;

/** Runs two tests of one endpoint, while nothing else is running, on a method that works and one that does not. */
@ExtendWith(OutputCaptureExtension.class)
class TestAnEndpointTest {

    record Run(String method, String checks, Result result) {}

    @Test
    void recordsWhatEachTestSaysAboutEachMethod(CapturedOutput output) throws Exception {
        Run status = run("works", "status", "right.status");
        Run title = run("works", "title", "right.title");
        Run brokenStatus = run("broken", "status", "broken.status");
        Run brokenTitle = run("broken", "title", "broken.title");

        assertThat(List.of(status, title, brokenStatus))
                .allSatisfy(run -> assertThat(run.result().failure()).isEmpty());
        assertThat(brokenTitle.result().failure()).contains("\"\"").contains("to contain").contains("\"Emma\"");
        // Spring started the application for the tests, and no web server with it.
        assertThat(output.getOut()).contains("Started BookControllerTest").doesNotContain("Tomcat");

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", List.of(status, title, brokenStatus, brokenTitle));
        recording.put("works", Recording.source(springlab.testanendpoint.right.BookController.class));
        recording.put("broken", Recording.source(springlab.testanendpoint.broken.BookController.class));
        recording.put("status", Recording.source(test("right.status.BookControllerTest")));
        recording.put("title", Recording.source(test("right.title.BookControllerTest")));
        recording.put("solution", Recording.source(springlab.testanendpoint.buildit.BookController.class));
        recording.put("solutionTest", Recording.source(test("buildit.BookControllerTest")));
        Recording.save("test-an-endpoint", recording);
    }

    /** "Now build it": book 1 is there, and 99 is 404. */
    @Test
    void theSolutionsTestsPass() throws Exception {
        assertThat(VisitorTests.run(test("buildit.BookControllerTest")))
                .hasSize(2)
                .allSatisfy(result -> assertThat(result.failure()).isEmpty());
    }

    /** The visitor's test classes are not public, as JUnit tests usually are not. */
    private static Class<?> test(String name) throws ClassNotFoundException {
        return Class.forName("springlab.testanendpoint." + name);
    }

    private static Run run(String method, String checks, String where) throws Exception {
        List<Result> results = VisitorTests.run(test(where + ".BookControllerTest"));
        assertThat(results).hasSize(1);
        return new Run(method, checks, results.getFirst());
    }
}
