package springlab.arealdatabaseinatest;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import springlab.Recording;
import springlab.testing.Database;
import springlab.testing.VisitorTests;
import springlab.testing.VisitorTests.Result;

/**
 * Runs one test of an import on H2 and on PostgreSQL, for two ways of writing the import, and
 * records what JUnit said, what the database answered to each insert and what was left in it.
 */
@ExtendWith(OutputCaptureExtension.class)
class ARealDatabaseInATestTest {

    private static final List<String> TITLES = List.of("Dune", "Emma", "Dune", "Ulysses");

    record Run(Result result, List<String> answers, List<String> rows) {}

    @Test
    void recordsWhatEachDatabaseDoes() throws Exception {
        Run catchingH2 = run("catching", "h2");
        Run catchingPostgres = run("catching", "postgres");
        Run onConflictH2 = run("onconflict", "h2");
        Run onConflictPostgres = run("onconflict", "postgres");

        assertThat(catchingH2.result().failure()).isEmpty();
        assertThat(catchingH2.answers()).containsExactly("added", "added", "duplicate", "added");
        assertThat(catchingH2.rows()).containsExactly("Dune", "Emma", "Ulysses");
        assertThat(catchingPostgres.result().failure()).contains("current transaction is aborted");
        assertThat(catchingPostgres.answers())
                .containsExactly("added", "added", "duplicate", "refused");
        assertThat(catchingPostgres.rows()).isEmpty();
        assertThat(onConflictPostgres.result().failure()).isEmpty();
        assertThat(onConflictPostgres.answers())
                .containsExactly("added", "added", "skipped", "added");
        assertThat(onConflictPostgres.rows()).containsExactly("Dune", "Emma", "Ulysses");
        assertThat(onConflictH2.result().failure()).startsWith("PreparedStatementCallback; bad SQL grammar");
        assertThat(onConflictH2.answers()).containsExactly("unreadable");
        assertThat(onConflictH2.rows()).isEmpty();

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("catchingH2", catchingH2);
        runs.put("catchingPostgres", catchingPostgres);
        runs.put("onConflictH2", onConflictH2);
        runs.put("onConflictPostgres", onConflictPostgres);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("titles", TITLES);
        recording.put("runs", runs);
        recording.put("catching", Recording.source(springlab.arealdatabaseinatest.catching.BookImport.class));
        recording.put("onConflict", Recording.source(springlab.arealdatabaseinatest.onconflict.BookImport.class));
        recording.put("h2Test", Recording.source(test("catching.h2.BookImportTest")));
        recording.put("postgresTest", Recording.source(test("catching.postgres.BookImportTest")));
        recording.put("table", Files.readString(Path.of("src/main/resources/db/books.sql")).strip());
        recording.put("solutionEntity",
                Recording.source(springlab.arealdatabaseinatest.buildit.Member.class));
        recording.put("solutionRepository",
                Recording.source(springlab.arealdatabaseinatest.buildit.MemberRepository.class));
        recording.put("solutionTest", Recording.source(test("buildit.MemberRepositoryTest")));
        Recording.save("a-real-database-in-a-test", recording);
    }

    /** "Now build it": the test passes, and it ran on PostgreSQL, not on H2. */
    @Test
    void theSolutionsTestRunsOnPostgres(CapturedOutput output) throws Exception {
        assertThat(VisitorTests.run(test("buildit.MemberRepositoryTest")))
                .singleElement()
                .satisfies(result -> assertThat(result.failure()).isEmpty());
        assertThat(output.getOut())
                .contains("postgres:17.12-alpine")
                .doesNotContain("jdbc:h2:");
    }

    /** The visitor's test classes are not public, as JUnit tests usually are not. */
    private static Class<?> test(String name) throws ClassNotFoundException {
        return Class.forName("springlab.arealdatabaseinatest." + name);
    }

    private static Run run(String writing, String database) throws Exception {
        List<Result> results = VisitorTests.run(test(writing + "." + database + ".BookImportTest"));
        assertThat(results).hasSize(1);

        // The same import once more, in an application whose statements are written down.
        Class<?> application = test(writing + ".LibraryApplication");
        String[] connection =
                database.equals("postgres") ? Database.empty().connection() : new String[0];
        try (var app = new SpringApplicationBuilder(application, Trace.class)
                .web(WebApplicationType.NONE)
                .run(connection)) {
            DataSource dataSource = app.getBean(DataSource.class);
            new ResourceDatabasePopulator(new ClassPathResource("db/books.sql")).execute(dataSource);
            Object books = app.getBean("bookImport");
            var add = books.getClass().getMethod("add", List.class);
            Trace.ANSWERS.clear();
            try {
                add.invoke(books, TITLES);
            } catch (java.lang.reflect.InvocationTargetException failed) {
                assertThat(failed.getCause()).isInstanceOf(DataAccessException.class);
            }
            List<String> answers = new ArrayList<>(Trace.ANSWERS);
            List<String> rows = JdbcClient.create(dataSource)
                    .sql("select title from book order by title")
                    .query(String.class)
                    .list();
            return new Run(results.getFirst(), answers, rows);
        }
    }
}
