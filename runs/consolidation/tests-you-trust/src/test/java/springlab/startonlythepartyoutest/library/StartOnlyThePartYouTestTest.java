package springlab.startonlythepartyoutest.library;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockingDetails;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import springlab.Recording;
import springlab.testing.VisitorTests;
import springlab.testing.VisitorTests.Result;

/**
 * Runs one test of one controller three times, changing only how much of the application it starts,
 * and records what JUnit said and which parts of the application were there.
 */
@ExtendWith(OutputCaptureExtension.class)
class StartOnlyThePartYouTestTest {

    record Part(String name, String role, String state) {}

    record Run(Result result, List<Part> parts) {}

    /** Which parts the last probe found. */
    private static List<Part> found;

    @Test
    void recordsWhatEachWayOfStartingSays() throws Exception {
        VisitorTests.run(WholeProbe.class);
        List<Part> whole = found;
        VisitorTests.run(SliceProbe.class);
        List<Part> standIn = found;
        // The slice without the stand-in starts nothing at all: the service is missing.
        List<Part> slice = standIn.stream()
                .map(part -> part.name().equals("BookService")
                        ? new Part(part.name(), part.role(), "missing") : part)
                .toList();

        Run wholeRun = new Run(only("whole"), whole);
        Run sliceRun = new Run(only("slice"), slice);
        Run standInRun = new Run(only("standin"), standIn);

        assertThat(wholeRun.result()).isEqualTo(new Result("anUnknownBookIs404", ""));
        assertThat(standInRun.result()).isEqualTo(new Result("anUnknownBookIs404", ""));
        assertThat(sliceRun.result().failure())
                .startsWith("No qualifying bean of type 'springlab.startonlythepartyoutest.library.BookService'");
        assertThat(whole).extracting(Part::state).containsOnly("started");
        assertThat(standIn).extracting(Part::state)
                .containsExactly("started", "started", "stand-in", "not started", "not started");

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("whole", wholeRun);
        runs.put("slice", sliceRun);
        runs.put("standIn", standInRun);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("wholeTest", Recording.source(test("whole")));
        recording.put("sliceTest", Recording.source(test("slice")));
        recording.put("standInTest", Recording.source(test("standin")));
        recording.put("controller", Recording.source(BookController.class));
        recording.put("service", Recording.source(BookService.class));
        recording.put("errors", Recording.source(Errors.class));
        recording.put("solutionController",
                Recording.source(springlab.startonlythepartyoutest.buildit.BookController.class));
        recording.put("solutionTest", Recording.source(
                Class.forName("springlab.startonlythepartyoutest.buildit.BookControllerTest")));
        Recording.save("start-only-the-part-you-test", recording);
    }

    /** "Now build it": both tests of the solution pass, and no database was opened for them. */
    @Test
    void theSolutionsTestsPass(CapturedOutput output) throws Exception {
        assertThat(VisitorTests.run(
                Class.forName("springlab.startonlythepartyoutest.buildit.BookControllerTest")))
                .hasSize(2)
                .allSatisfy(result -> assertThat(result.failure()).isEmpty());
        assertThat(output.getOut()).doesNotContain("HikariPool");
    }

    /** The visitor's test classes are not public, as JUnit tests usually are not. */
    private static Class<?> test(String folder) throws ClassNotFoundException {
        return Class.forName(
                "springlab.startonlythepartyoutest.library." + folder + ".BookControllerTest");
    }

    private static Result only(String folder) throws Exception {
        List<Result> results = VisitorTests.run(test(folder));
        assertThat(results).hasSize(1);
        return results.getFirst();
    }

    private static List<Part> parts(ApplicationContext app) {
        return List.of(
                part(app, "BookController", "@RestController", BookController.class),
                part(app, "Errors", "@RestControllerAdvice", Errors.class),
                part(app, "BookService", "@Service", BookService.class),
                part(app, "BookRepository", "repository", BookRepository.class),
                part(app, "DataSource", "database", DataSource.class));
    }

    private static Part part(ApplicationContext app, String name, String role, Class<?> type) {
        var beans = app.getBeansOfType(type).values();
        String state = beans.isEmpty() ? "not started"
                : mockingDetails(beans.iterator().next()).isMock() ? "stand-in" : "started";
        return new Part(name, role, state);
    }

    /** Set up as the test that starts everything. */
    @SpringBootTest
    static class WholeProbe {
        @Autowired
        ApplicationContext app;

        @Test
        void look() {
            found = parts(app);
        }
    }

    /** Set up as the slice with its stand-in. */
    @WebMvcTest(BookController.class)
    static class SliceProbe {
        @Autowired
        ApplicationContext app;

        @MockitoBean
        BookService books;

        @Test
        void look() {
            found = parts(app);
        }
    }
}
