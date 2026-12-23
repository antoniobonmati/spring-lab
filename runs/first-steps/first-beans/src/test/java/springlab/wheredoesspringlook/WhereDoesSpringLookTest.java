package springlab.wheredoesspringlook;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.Recording;
import springlab.Web;

/** Runs the same application with Greeter in three folders and records what each one did. */
@ExtendWith(OutputCaptureExtension.class)
class WhereDoesSpringLookTest {

    /** Spring Boot's own report of a failed start. */
    record Problem(String description, String action) {}

    /** One place for Greeter. "answer" is what /hello said, "problem" why nothing started. */
    record Place(List<String> files, String greeter, String application, String answer, Problem problem) {}

    private static final Path SOURCES = Path.of("src/main/java/springlab/wheredoesspringlook");

    @Test
    void recordsWhichFoldersSpringSearches(CapturedOutput output) throws Exception {
        Place same = run(output, "same", "hello", springlab.wheredoesspringlook.same.hello.HelloApplication.class);
        Place inside = run(
                output, "inside", "hello/words", springlab.wheredoesspringlook.inside.hello.HelloApplication.class);
        Place beside =
                run(output, "beside", "words", springlab.wheredoesspringlook.beside.hello.HelloApplication.class);

        assertThat(same.answer()).isEqualTo("Hello!");
        assertThat(inside.answer()).isEqualTo("Hello!");
        assertThat(beside.answer()).isNull();
        assertThat(beside.problem().description())
                .isEqualTo("Parameter 0 of constructor in com.example.hello.HelloController required a bean of type "
                        + "'com.example.words.Greeter' that could not be found.");

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("same", same);
        recording.put("inside", inside);
        recording.put("beside", beside);
        recording.put("solutionGreeter", file("buildit", "hello/words/Greeter.java"));
        recording.put("solutionGuestList", file("buildit", "hello/guests/GuestList.java"));
        recording.put("solutionFiles", files("buildit"));
        Recording.save("where-does-spring-look", recording);
    }

    @SpringBootApplication(scanBasePackages = "springlab.wheredoesspringlook.beside")
    static class LooksWider {}

    /** "In depth": the folders Spring searches can be named. */
    @Test
    void theFolderNextDoorIsFoundWhenTheApplicationNamesIt() throws Exception {
        try (var app = Web.start(LooksWider.class)) {
            assertThat(Web.get(app, "/hello")).isEqualTo("Hello!");
        }
    }

    @Test
    void theSolutionAnswersWithItsTwoNewFolders() throws Exception {
        try (var app = Web.start(springlab.wheredoesspringlook.buildit.hello.HelloApplication.class)) {
            assertThat(Web.get(app, "/hello")).isEqualTo("Hello, Ada and Grace!");
        }
    }

    private static Place run(CapturedOutput output, String variant, String greeterFolder, Class<?> application)
            throws Exception {
        String answer = null;
        Problem problem = null;
        int start = output.getOut().length();
        try (ConfigurableApplicationContext app = Web.start(application)) {
            answer = Web.get(app, "/hello");
        } catch (RuntimeException failedToStart) {
            var report = Pattern.compile("Description:\\s+(.+?)\\R\\s+Action:\\s+(.+?)\\R")
                    .matcher(output.getOut().substring(start));
            assertThat(report.find()).isTrue();
            problem = new Problem(shorten(variant, report.group(1)), shorten(variant, report.group(2)));
        }
        return new Place(
                files(variant),
                file(variant, greeterFolder + "/Greeter.java"),
                file(variant, "hello/HelloApplication.java"),
                answer,
                problem);
    }

    /** Package names as they are in the visitor's project. */
    private static String shorten(String variant, String text) {
        return text.replace("springlab.wheredoesspringlook." + variant + ".", "com.example.");
    }

    private static String file(String variant, String path) throws IOException {
        return shorten(variant, Files.readString(SOURCES.resolve(variant).resolve(path))).strip();
    }

    private static List<String> files(String variant) throws IOException {
        Path root = SOURCES.resolve(variant);
        try (var paths = Files.walk(root)) {
            return paths.filter(Files::isRegularFile)
                    .map(path -> root.relativize(path).toString().replace('\\', '/'))
                    .sorted()
                    .toList();
        }
    }
}
