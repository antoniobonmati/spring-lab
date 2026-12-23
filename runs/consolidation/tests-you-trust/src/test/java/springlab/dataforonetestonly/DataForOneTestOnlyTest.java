package springlab.dataforonetestonly;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import springlab.Recording;
import springlab.testing.VisitorTests;
import springlab.testing.VisitorTests.Result;

/**
 * Runs two tests of one library one after the other, in both orders, for four ways of keeping their
 * data apart, and records what JUnit said and what the table held after each test.
 */
class DataForOneTestOnlyTest {

    private static final String ADDS = "addsABook";
    private static final String COUNTS = "startsEmpty";

    /** What one test said, and the titles in the table when it had finished. */
    record Step(Result result, List<String> rows) {}

    record Run(Step addingFirst, Step countingSecond, Step countingFirst, Step addingSecond) {}

    /** The same database for every run, so that it can be read from here. */
    private static final String URL = "jdbc:h2:mem:one-test-only;DB_CLOSE_DELAY=-1";

    @Test
    void recordsWhatIsLeftBehind() throws Exception {
        System.setProperty("spring.datasource.url", URL);
        try {
            Map<String, Run> runs = new LinkedHashMap<>();
            for (String way : List.of("nothing", "rolledBack", "request", "deleted")) {
                runs.put(way, run(way));
            }

            // Left alone, or rolled back around a real request: the book stays for the next test.
            for (String way : List.of("nothing", "request")) {
                Run run = runs.get(way);
                assertThat(run.addingFirst().rows()).containsExactly("Emma");
                assertThat(run.countingSecond().result().failure()).contains("expected: 0L");
                // In the other order both pass.
                assertThat(run.countingFirst().result().failure()).isEmpty();
                assertThat(run.addingSecond().result().failure()).isEmpty();
            }
            for (String way : List.of("rolledBack", "deleted")) {
                Run run = runs.get(way);
                for (Step step : steps(run)) {
                    assertThat(step.result().failure()).isEmpty();
                }
            }
            assertThat(runs.get("rolledBack").addingFirst().rows()).isEmpty();
            // Deleting happens before a test, so its own rows stay until the next one.
            assertThat(runs.get("deleted").addingFirst().rows()).containsExactly("Emma");
            assertThat(runs.get("deleted").countingSecond().rows()).isEmpty();

            Map<String, Object> recording = new LinkedHashMap<>();
            recording.put("springBoot", SpringBootVersion.getVersion());
            recording.put("runs", runs);
            for (String way : runs.keySet()) {
                recording.put(way + "Test", Recording.source(test(way)));
            }
            recording.put("controller", Recording.source(BookController.class));
            recording.put("solutionTest", Recording.source(test("buildit")));
            Recording.save("data-for-one-test-only", recording);
        } finally {
            System.clearProperty("spring.datasource.url");
        }
    }

    /** "Now build it": both tests pass, in either order. */
    @Test
    void theSolutionsTestsPassInEitherOrder() throws Exception {
        System.setProperty("spring.datasource.url", URL);
        try {
            for (Step step : steps(run("buildit"))) {
                assertThat(step.result().failure()).isEmpty();
            }
        } finally {
            System.clearProperty("spring.datasource.url");
        }
    }

    private static List<Step> steps(Run run) {
        return List.of(run.addingFirst(), run.countingSecond(),
                run.countingFirst(), run.addingSecond());
    }

    /** The visitor's test classes are not public, as JUnit tests usually are not. */
    private static Class<?> test(String way) throws ClassNotFoundException {
        return Class.forName(
                "springlab.dataforonetestonly." + way.toLowerCase() + ".LibraryTest");
    }

    private static Run run(String way) throws Exception {
        Class<?> tests = test(way);
        // Each of the two passes when it runs alone.
        for (String method : List.of(ADDS, COUNTS)) {
            empty();
            assertThat(VisitorTests.run(tests, method).failure()).isEmpty();
        }
        List<Step> steps = new ArrayList<>();
        for (List<String> order : List.of(List.of(ADDS, COUNTS), List.of(COUNTS, ADDS))) {
            empty();
            for (String method : order) {
                Result result = VisitorTests.run(tests, method);
                steps.add(new Step(result, rows()));
            }
        }
        return new Run(steps.get(0), steps.get(1), steps.get(2), steps.get(3));
    }

    private static JdbcClient database() {
        return JdbcClient.create(new DriverManagerDataSource(URL, "sa", ""));
    }

    /** As a new run of the tests finds it. There is no table before the first application. */
    private static void empty() {
        if (database().sql("select count(*) from information_schema.tables where table_name = 'BOOK'")
                .query(Integer.class).single() > 0) {
            database().sql("delete from book").update();
        }
    }

    private static List<String> rows() {
        return database().sql("select title from book order by title").query(String.class).list();
    }
}
