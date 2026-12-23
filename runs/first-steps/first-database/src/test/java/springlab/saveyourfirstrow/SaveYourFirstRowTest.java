package springlab.saveyourfirstrow;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import springlab.Recording;
import springlab.Web;
import springlab.saveyourfirstrow.buildit.MembersApplication;
import springlab.saveyourfirstrow.library.BookRepository;
import springlab.saveyourfirstrow.library.LibraryApplication;

/** Saves a book, stops the program, starts it again and asks for the books. */
@ExtendWith(OutputCaptureExtension.class)
class SaveYourFirstRowTest {

    /** What one database answered: to the POST, to a GET, and to the same GET after a restart. */
    record Run(String database, int status, String saved, String before, String after) {}

    private static final String FILE = "spring.datasource.url=jdbc:h2:file:./data/books";
    private static final String UPDATE = "spring.jpa.hibernate.ddl-auto=update";
    private static final String DUNE = "{\"title\":\"Dune\",\"id\":1}";
    private static final String SENT = "{\"title\":\"Dune\"}";

    @Test
    void recordsWhatIsLeftAfterARestart(@TempDir Path folder, CapturedOutput output) throws Exception {
        Run memory = run("memory", List.of("--spring.jpa.show-sql=true"));
        List<String> statements = statements(output);
        Run file = run("file", arguments(folder));

        assertThat(memory).isEqualTo(new Run("memory", 200, DUNE, "[" + DUNE + "]", "[]"));
        assertThat(file).isEqualTo(new Run("file", 200, DUNE, "[" + DUNE + "]", "[" + DUNE + "]"));
        // In memory the table is made again at each of the two starts.
        assertThat(statements.stream().filter(sql -> sql.startsWith("create table"))).hasSize(2);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("sent", SENT);
        recording.put("runs", List.of(memory, file));
        recording.put("createTable", first(statements, "create table"));
        recording.put("insert", first(statements, "insert"));
        recording.put("fileSettings", FILE + "\n" + UPDATE);
        recording.put("dependencies", dependencies("spring-boot-starter-data-jpa", "h2"));
        recording.put("book", Recording.source(springlab.saveyourfirstrow.library.Book.class));
        recording.put("newBook", Recording.source(springlab.saveyourfirstrow.library.NewBook.class));
        recording.put("repository", Recording.source(BookRepository.class));
        recording.put("controller", Recording.source(springlab.saveyourfirstrow.library.BookController.class));
        recording.put("solutionMember", Recording.source(springlab.saveyourfirstrow.buildit.Member.class));
        recording.put("solutionNewMember", Recording.source(springlab.saveyourfirstrow.buildit.NewMember.class));
        recording.put("solutionRepository", Recording.source(springlab.saveyourfirstrow.buildit.MemberRepository.class));
        recording.put("solutionController", Recording.source(springlab.saveyourfirstrow.buildit.MemberController.class));
        Recording.save("save-your-first-row", recording);
    }

    /** "In depth": you wrote an interface, and Spring made the object. */
    @Test
    void springMakesTheObjectBehindTheInterface() {
        try (var app = Web.start(LibraryApplication.class)) {
            assertThat(Proxy.isProxyClass(app.getBean(BookRepository.class).getClass())).isTrue();
        }
    }

    /** "In depth": for a database in a file, Spring makes no table unless you ask. */
    @Test
    void aFileNeedsItsTable(@TempDir Path folder, CapturedOutput output) throws Exception {
        try (var app = Web.start(List.of(arguments(folder).getFirst()), LibraryApplication.class)) {
            assertThat(Web.post(app, "/books", "application/json", SENT).statusCode()).isEqualTo(500);
            assertThat(output.getOut()).contains("Table \"BOOK\" not found");
        }
    }

    /** "Now build it": Ana is saved and listed, and gone after a restart. */
    @Test
    void theSolutionSavesMembers() throws Exception {
        String ana = "{\"name\":\"Ana\",\"id\":1}";
        try (var app = Web.start(MembersApplication.class)) {
            assertThat(Web.post(app, "/members", "application/json", "{\"name\":\"Ana\"}").body())
                    .isEqualTo(ana);
            assertThat(Web.get(app, "/members")).isEqualTo("[" + ana + "]");
        }
        try (var app = Web.start(MembersApplication.class)) {
            assertThat(Web.get(app, "/members")).isEqualTo("[]");
        }
    }

    private static Run run(String database, List<String> arguments) throws Exception {
        int status;
        String saved;
        String before;
        try (var app = Web.start(arguments, LibraryApplication.class)) {
            var response = Web.post(app, "/books", "application/json", SENT);
            status = response.statusCode();
            saved = response.body();
            before = Web.get(app, "/books");
        }
        try (var app = Web.start(arguments, LibraryApplication.class)) {
            return new Run(database, status, saved, before, Web.get(app, "/books"));
        }
    }

    /** The two lines of the page, with the folder of the test in place of "./data". */
    private static List<String> arguments(Path folder) {
        return List.of("--" + FILE.replace("./data", folder.toString()), "--" + UPDATE);
    }

    private static List<String> statements(CapturedOutput output) {
        return output.getOut()
                .lines()
                .filter(line -> line.startsWith("Hibernate: "))
                .map(line -> line.substring("Hibernate: ".length()))
                .toList();
    }

    private static String first(List<String> statements, String start) {
        return statements.stream().filter(sql -> sql.startsWith(start)).findFirst().orElseThrow();
    }

    /** The lines of this module's pom.xml that the visitor copies into theirs. */
    private static String dependencies(String... artifacts) throws IOException {
        var blocks = Pattern.compile("(?s)<dependency>.*?</dependency>")
                .matcher(Files.readString(Path.of("pom.xml")))
                .results()
                .map(match -> match.group().replace("\n\t\t", "\n").replace("\t", "    "))
                .toList();
        var wanted = new ArrayList<String>();
        for (String artifact : artifacts) {
            wanted.add(blocks.stream()
                    .filter(block -> block.contains("<artifactId>" + artifact + "</artifactId>"))
                    .findFirst()
                    .orElseThrow());
        }
        return String.join("\n", wanted);
    }
}
