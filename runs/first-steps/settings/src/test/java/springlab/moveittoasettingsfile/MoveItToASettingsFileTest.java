package springlab.moveittoasettingsfile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import springlab.Recording;
import springlab.Web;
import springlab.WithResources;
import springlab.moveittoasettingsfile.app.HelloApplication;
import springlab.moveittoasettingsfile.app.HelloController;
import springlab.moveittoasettingsfile.buildit.BookController;

/** Runs a program, edits its application.properties, and records what it answers each time. */
class MoveItToASettingsFileTest {

    private static final String FIRST = "greeting=Hello";
    private static final String CHANGED = "greeting=Good morning";
    private static final String ARGUMENT = "--greeting=Hi";
    private static final String SOLUTION = "books.limit=1";

    @Test
    void recordsWhenTheFileIsRead(@TempDir Path resources) throws Exception {
        Path file = resources.resolve("application.properties");
        Files.writeString(file, FIRST);
        String started;
        String saved;
        try (var app = WithResources.start(resources, HelloApplication.class)) {
            started = Web.get(app, "/hello");
            Files.writeString(file, CHANGED);
            saved = Web.get(app, "/hello");
        }
        String restarted = hello(resources);
        String argued = hello(resources, ARGUMENT);
        Files.writeString(file, "");
        String problem;
        try {
            hello(resources);
            throw new AssertionError("It started without a greeting");
        } catch (RuntimeException failedToStart) {
            problem = NestedExceptionUtils.getMostSpecificCause(failedToStart).getMessage();
        }

        assertThat(started).isEqualTo("Hello!");
        assertThat(saved).isEqualTo("Hello!");
        assertThat(restarted).isEqualTo("Good morning!");
        assertThat(argued).isEqualTo("Hi!");
        assertThat(problem).isEqualTo("Could not resolve placeholder 'greeting' in value \"${greeting}\"");

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("first", FIRST);
        recording.put("changed", CHANGED);
        recording.put("started", started);
        recording.put("saved", saved);
        recording.put("restarted", restarted);
        recording.put("argument", ARGUMENT);
        recording.put("argued", argued);
        recording.put("problem", problem);
        recording.put("controller", Recording.source(HelloController.class));
        recording.put("solutionProperties", SOLUTION);
        recording.put("solution", Recording.source(BookController.class));
        Recording.save("move-it-to-a-settings-file", recording);
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class App {}

    @RestController
    static class Numbers {
        private final String word;
        private final int times;

        Numbers(@Value("${greeting:Welcome}") String word, @Value("${times:1}") int times) {
            this.word = word;
            this.times = times;
        }

        @GetMapping("/again")
        String again() {
            return word.repeat(times);
        }
    }

    /** "In depth": a value to fall back on, and a number made from text. */
    @Test
    void aValueCanHaveAFallbackAndAType() throws Exception {
        try (var app = Web.start(App.class, Numbers.class)) {
            assertThat(Web.get(app, "/again")).isEqualTo("Welcome");
        }
        try (var app = Web.start(List.of("--times=3"), App.class, Numbers.class)) {
            assertThat(Web.get(app, "/again")).isEqualTo("WelcomeWelcomeWelcome");
        }
        assertThatThrownBy(() -> Web.start(List.of("--times=many"), App.class, Numbers.class))
                .rootCause()
                .isInstanceOf(NumberFormatException.class);
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @Import(BookController.class)
    static class Library {}

    /** "Now build it": the limit comes from the file, and is 10 without it. */
    @Test
    void theSolutionShowsAsManyBooksAsTheFileSays(@TempDir Path resources) throws Exception {
        try (var app = WithResources.start(resources, Library.class)) {
            assertThat(Web.get(app, "/books")).isEqualTo("[\"Emma\",\"Persuasion\",\"Dune\"]");
        }
        Files.writeString(resources.resolve("application.properties"), SOLUTION);
        try (var app = WithResources.start(resources, Library.class)) {
            assertThat(Web.get(app, "/books")).isEqualTo("[\"Emma\"]");
        }
    }

    private static String hello(Path resources, String... arguments) throws Exception {
        try (var app = WithResources.start(resources, HelloApplication.class, arguments)) {
            return Web.get(app, "/hello");
        }
    }
}
