package springlab.askwithamethodname;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.NestedExceptionUtils;
import springlab.Recording;
import springlab.Web;
import springlab.askwithamethodname.buildit.MembersApplication;
import tools.jackson.databind.json.JsonMapper;

/** Declares three method names and asks for books with each. */
@ExtendWith(OutputCaptureExtension.class)
class AskWithAMethodNameTest {

    /** "titles" are the books that came back for /books?title=asked. */
    record Answer(String asked, List<String> titles) {}

    /** "problem" is why the application did not start, and empty when it did. */
    record Run(String method, boolean started, String problem, String sql, List<Answer> answers) {}

    record Code(String repository, String controller) {}

    private static final List<String> SHELF = List.of("Dune", "Dune Messiah", "Emma");

    @Test
    void recordsWhatEachMethodNameDoes(CapturedOutput output) throws Exception {
        Run exact = run("findByTitle", springlab.askwithamethodname.exact.LibraryApplication.class, output);
        Run part = run("findByTitleContaining", springlab.askwithamethodname.part.LibraryApplication.class, output);
        Run typo = run("findByTitel", springlab.askwithamethodname.typo.LibraryApplication.class, output);

        assertThat(exact.answers())
                .containsExactly(new Answer("Dune", List.of("Dune")), new Answer("dune", List.of()));
        assertThat(part.answers())
                .containsExactly(new Answer("Dune", List.of("Dune", "Dune Messiah")), new Answer("dune", List.of()));
        assertThat(exact.sql()).startsWith("select ").endsWith(".title=?");
        assertThat(part.sql()).contains(".title like ?");
        assertThat(typo.started()).isFalse();
        assertThat(typo.problem()).startsWith("No property 'titel' found for type 'Book'");
        assertThat(typo.answers()).isEmpty();

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("shelf", SHELF);
        recording.put("runs", List.of(exact, part, typo));
        Map<String, Code> code = new LinkedHashMap<>();
        code.put("findByTitle", code(
                        springlab.askwithamethodname.exact.BookRepository.class,
                        springlab.askwithamethodname.exact.BookController.class));
        code.put("findByTitleContaining", code(
                        springlab.askwithamethodname.part.BookRepository.class,
                        springlab.askwithamethodname.part.BookController.class));
        code.put("findByTitel", code(
                        springlab.askwithamethodname.typo.BookRepository.class,
                        springlab.askwithamethodname.typo.BookController.class));
        recording.put("code", code);
        recording.put("solutionRepository", Recording.source(springlab.askwithamethodname.buildit.MemberRepository.class));
        recording.put("solutionController", Recording.source(springlab.askwithamethodname.buildit.MemberController.class));
        Recording.save("ask-with-a-method-name", recording);
    }

    /** "In depth": more words in the name ask for more. */
    @Test
    void theOtherWords() {
        try (var app = Web.start(springlab.askwithamethodname.words.LibraryApplication.class)) {
            var books = app.getBean(springlab.askwithamethodname.words.BookRepository.class);
            SHELF.forEach(title -> books.save(new springlab.askwithamethodname.words.Book(title)));
            assertThat(books.findByTitleIgnoreCase("dune")).hasSize(1);
            assertThat(books.existsByTitle("Emma")).isTrue();
            assertThat(books.countByTitleStartingWith("Dune")).isEqualTo(2);
        }
    }

    /** "Now build it": the members whose name starts with a letter. */
    @Test
    void theSolutionFindsMembersByTheStartOfTheirName() throws Exception {
        try (var app = Web.start(MembersApplication.class)) {
            for (String name : List.of("Ana", "Ben", "Alba")) {
                Web.post(app, "/members", "application/json", "{\"name\":\"" + name + "\"}");
            }
            assertThat(Web.get(app, "/members?start=A"))
                    .isEqualTo("[{\"name\":\"Ana\",\"id\":1},{\"name\":\"Alba\",\"id\":3}]");
            assertThat(Web.get(app, "/members?start=Z")).isEqualTo("[]");
        }
    }

    private static Code code(Class<?> repository, Class<?> controller) throws Exception {
        return new Code(Recording.source(repository), Recording.source(controller));
    }

    private static Run run(String method, Class<?> application, CapturedOutput output) throws Exception {
        ConfigurableApplicationContext app = null;
        Throwable failure = null;
        try {
            app = Web.start(List.of("--spring.jpa.show-sql=true"), application);
        } catch (RuntimeException thrown) {
            failure = thrown;
        }
        if (app == null) {
            String problem = NestedExceptionUtils.getMostSpecificCause(failure).getMessage();
            return new Run(method, false, problem, "", List.of());
        }
        try (var running = app) {
            for (String title : SHELF) {
                Web.post(running, "/books", "application/json", "{\"title\":\"" + title + "\"}");
            }
            List<Answer> answers = new ArrayList<>();
            for (String asked : List.of("Dune", "dune")) {
                String body = Web.get(running, "/books?title=" + asked);
                List<String> titles = JsonMapper.shared().readTree(body).valueStream()
                        .map(book -> book.get("title").asString())
                        .toList();
                answers.add(new Answer(asked, titles));
            }
            String sql = output.getOut().lines()
                    .filter(line -> line.startsWith("Hibernate: select"))
                    .reduce((first, second) -> second)
                    .orElseThrow()
                    .substring("Hibernate: ".length());
            return new Run(method, true, "", sql, answers);
        }
    }
}
