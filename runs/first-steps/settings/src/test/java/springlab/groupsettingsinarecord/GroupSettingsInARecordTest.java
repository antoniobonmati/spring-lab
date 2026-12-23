package springlab.groupsettingsinarecord;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import jakarta.validation.constraints.Min;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import springlab.Recording;
import springlab.Web;
import springlab.WithResources;

/** Starts a shop with four files and records what its record holds, with and without rules. */
@ExtendWith(OutputCaptureExtension.class)
class GroupSettingsInARecordTest {

    /** Spring Boot's own report of a setting it cannot take. */
    record Problem(String property, String value, String reason) {}

    /** "answer" is what /shop said, "problem" why nothing started. */
    record Start(boolean checked, String file, String answer, Problem problem) {}

    private static final Map<String, String> FILES = new LinkedHashMap<>();

    static {
        FILES.put("typo", "shop.name=Corner Books\nshop.max-boks=5");
        FILES.put("right", "shop.name=Corner Books\nshop.max-books=5");
        FILES.put("camel", "shop.name=Corner Books\nshop.maxBooks=5");
        FILES.put("word", "shop.name=Corner Books\nshop.max-books=five");
    }

    private static final String SOLUTION = "library.name=Town Library";

    private static Locale before;

    /** The messages of the rules are in English whatever the computer speaks. */
    @BeforeAll
    static void speakEnglish() {
        before = Locale.getDefault();
        Locale.setDefault(Locale.ENGLISH);
    }

    @AfterAll
    static void speakAsBefore() {
        Locale.setDefault(before);
    }

    @Test
    void recordsWhatEachFileBecomes(@TempDir Path resources, CapturedOutput output) throws Exception {
        List<Start> starts = new ArrayList<>();
        for (var entry : FILES.entrySet()) {
            Files.writeString(resources.resolve("application.properties"), entry.getValue());
            starts.add(start(
                    false, entry.getKey(), resources, output, springlab.groupsettingsinarecord.plain.ShopApplication.class));
            starts.add(start(
                    true, entry.getKey(), resources, output, springlab.groupsettingsinarecord.checked.ShopApplication.class));
        }

        String five = "Corner Books lends up to 5 books";
        var word = new Problem("shop.max-books", "five", "failed to convert java.lang.String to int");
        var checkedWord = new Problem(
                "shop.max-books",
                "five",
                "failed to convert java.lang.String to @jakarta.validation.constraints.Min int");
        assertThat(starts)
                .extracting(Start::file, Start::checked, Start::answer, Start::problem)
                .containsExactly(
                        tuple("typo", false, "Corner Books lends up to 0 books", null),
                        tuple("typo", true, null,
                                new Problem("shop.maxBooks", "0", "must be greater than or equal to 1")),
                        tuple("right", false, five, null),
                        tuple("right", true, five, null),
                        tuple("camel", false, five, null),
                        tuple("camel", true, five, null),
                        tuple("word", false, null, word),
                        tuple("word", true, null, checkedWord));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("files", FILES);
        recording.put("starts", starts);
        recording.put("application",
                Recording.source(springlab.groupsettingsinarecord.plain.ShopApplication.class));
        recording.put("controller", Recording.source(springlab.groupsettingsinarecord.plain.ShopController.class));
        recording.put("plain", Recording.source(springlab.groupsettingsinarecord.plain.ShopSettings.class));
        recording.put("checked", Recording.source(springlab.groupsettingsinarecord.checked.ShopSettings.class));
        recording.put("solutionProperties", SOLUTION);
        recording.put("solutionSettings",
                Recording.source(springlab.groupsettingsinarecord.buildit.LibrarySettings.class));
        recording.put("solutionApplication",
                Recording.source(springlab.groupsettingsinarecord.buildit.LibraryApplication.class));
        recording.put("solution",
                Recording.source(springlab.groupsettingsinarecord.buildit.LibraryController.class));
        Recording.save("group-settings-in-a-record", recording);
    }

    @ConfigurationProperties("shop")
    record Unchecked(@Min(1) int maxBooks) {}

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @EnableConfigurationProperties(Unchecked.class)
    static class WithoutValidated {}

    /** "In depth": without @Validated, nobody reads the rules. */
    @Test
    void rulesWithoutValidatedAreNotChecked() {
        try (var app = Web.start(WithoutValidated.class)) {
            assertThat(app.getBean(Unchecked.class).maxBooks()).isZero();
        }
    }

    /** "Now build it": 14 days without a line, and no start with a bad value or no name. */
    @Test
    void theSolutionRefusesSettingsThatMakeNoSense(@TempDir Path resources) throws Exception {
        Path file = resources.resolve("application.properties");
        Class<?> library = springlab.groupsettingsinarecord.buildit.LibraryApplication.class;
        Files.writeString(file, SOLUTION);
        try (var app = WithResources.start(resources, library)) {
            assertThat(Web.get(app, "/library")).isEqualTo("Town Library: loans last 14 days");
        }
        Files.writeString(file, SOLUTION + "\nlibrary.days=0");
        assertThatThrownBy(() -> WithResources.start(resources, library))
                .hasStackTraceContaining("library.days");
        Files.writeString(file, "library.days=7");
        assertThatThrownBy(() -> WithResources.start(resources, library))
                .hasStackTraceContaining("on field 'name'");
    }

    private static Start start(
            boolean checked, String file, Path resources, CapturedOutput output, Class<?> application)
            throws Exception {
        int from = output.getOut().length();
        try (var app = WithResources.start(resources, application)) {
            return new Start(checked, file, Web.get(app, "/shop"), null);
        } catch (RuntimeException failedToStart) {
            var report = Pattern.compile(
                            "Property: (\\S+)\\R\\s+Value: \"(.*)\"\\R(?:\\s+Origin: .*\\R)?\\s+Reason: (.+?)(?: \\(caused by|\\R)")
                    .matcher(output.getOut().substring(from));
            assertThat(report.find()).isTrue();
            return new Start(checked, file, null, new Problem(report.group(1), report.group(2), report.group(3)));
        }
    }
}
