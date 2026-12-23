package springlab.finditagain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
import org.springframework.data.repository.CrudRepository;
import springlab.Recording;
import springlab.Web;
import springlab.finditagain.buildit.MembersApplication;

/** Saves a book and asks for it by its id, with and without the empty constructor. */
@ExtendWith(OutputCaptureExtension.class)
class FindItAgainTest {

    record Answer(String request, int status, String body) {}

    /** "problem" is why finding failed, and empty when it did not. */
    record Run(String book, List<Answer> answers, String problem) {}

    private static final String SENT = "{\"title\":\"Dune\"}";
    private static final String DUNE = "{\"title\":\"Dune\",\"id\":1}";

    @Test
    void recordsWhatFindingDoesWithEachBook(CapturedOutput output) throws Exception {
        Run one = run("one", springlab.finditagain.one.LibraryApplication.class,
                springlab.finditagain.one.BookRepository.class);
        // The application started all the same, and said so in one quiet line.
        String warning = "No default (no-argument) constructor for class [springlab.finditagain.one.Book]";
        assertThat(output.getOut().lines().filter(line -> line.contains(warning)))
                .singleElement()
                .asString()
                .contains(" INFO ");
        Run both = run("both", springlab.finditagain.both.LibraryApplication.class,
                springlab.finditagain.both.BookRepository.class);

        assertThat(one.answers().get(0)).isEqualTo(new Answer("POST /books", 200, DUNE));
        assertThat(one.answers().get(1).status()).isEqualTo(500);
        assertThat(one.answers().get(2)).isEqualTo(new Answer("GET /books/99", 404, ""));
        assertThat(one.problem()).isEqualTo("No default constructor for entity 'Book'");
        assertThat(both)
                .isEqualTo(new Run("both", List.of(
                        new Answer("POST /books", 200, DUNE),
                        new Answer("GET /books/1", 200, DUNE),
                        new Answer("GET /books/99", 404, "")), ""));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("sent", SENT);
        recording.put("runs", List.of(one, both));
        recording.put("one", Recording.source(springlab.finditagain.one.Book.class));
        recording.put("both", Recording.source(springlab.finditagain.both.Book.class));
        recording.put("controller", Recording.source(springlab.finditagain.both.BookController.class));
        recording.put("repository", Recording.source(springlab.finditagain.both.BookRepository.class));
        recording.put("solutionMember", Recording.source(springlab.finditagain.buildit.Member.class));
        recording.put("solutionController", Recording.source(springlab.finditagain.buildit.MemberController.class));
        Recording.save("find-it-again", recording);
    }

    /** "In depth": the id the database chose cannot be written into a record. */
    @Test
    void aRecordIsNoEntity() {
        try (var app = Web.start(springlab.finditagain.asrecord.LibraryApplication.class)) {
            var books = app.getBean(springlab.finditagain.asrecord.BookRepository.class);
            assertThatThrownBy(() -> books.save(new springlab.finditagain.asrecord.Book(null, "Dune")))
                    .hasMessageContaining("Could not set value of type");
        }
    }

    /** "Now build it": the member that was saved, and 404 for a number nobody has. */
    @Test
    void theSolutionFindsAMember() throws Exception {
        try (var app = Web.start(MembersApplication.class)) {
            Web.post(app, "/members", "application/json", "{\"name\":\"Ana\"}");
            assertThat(Web.get(app, "/members/1")).isEqualTo("{\"name\":\"Ana\",\"id\":1}");
            assertThat(Web.send(app, "GET", "/members/9").statusCode()).isEqualTo(404);
        }
    }

    private static Run run(String book, Class<?> application, Class<? extends CrudRepository<?, Long>> repository)
            throws Exception {
        try (var app = Web.start(application)) {
            List<Answer> answers = new ArrayList<>();
            var saved = Web.post(app, "/books", "application/json", SENT);
            answers.add(new Answer("POST /books", saved.statusCode(), saved.body()));
            for (String path : List.of("/books/1", "/books/99")) {
                var response = Web.send(app, "GET", path);
                // An error's body holds the time of the request, which would differ in every run.
                String body = response.statusCode() == 500 ? "" : response.body();
                answers.add(new Answer("GET " + path, response.statusCode(), body));
            }
            return new Run(book, answers, problem(app, application, repository));
        }
    }

    /** What the repository itself says when it cannot build the book. */
    private static String problem(
            ConfigurableApplicationContext app, Class<?> application, Class<? extends CrudRepository<?, Long>> type) {
        Throwable thrown = catchThrowable(() -> app.getBean(type).findById(1L));
        if (thrown == null) {
            return "";
        }
        return NestedExceptionUtils.getMostSpecificCause(thrown)
                .getMessage()
                .replace(application.getPackageName() + ".", "");
    }
}
