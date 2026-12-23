package springlab.oneprofileforeachplace;

import static org.assertj.core.api.Assertions.assertThat;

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
import org.springframework.core.env.ConfigurableEnvironment;
import springlab.Recording;
import springlab.Web;
import springlab.WithResources;
import springlab.groupsettingsinarecord.buildit.LibraryApplication;

/** Starts one shop with no profile, with prod and with a misspelled name, and records what it has. */
@ExtendWith(OutputCaptureExtension.class)
class OneProfileForEachPlaceTest {

    /** A setting the program holds, and the file it came from. */
    record Held(String name, String value, String from) {}

    /** "log" is the line in which Spring says which profile is on. */
    record Start(String profile, String log, String answer, List<Held> held) {}

    private static final String BASE = "shop.name=Corner Books\nshop.payments=test money";
    private static final String PROD = "shop.payments=real money";

    private static final Map<String, String> SOLUTION = new LinkedHashMap<>();

    static {
        SOLUTION.put("application.properties", "library.name=Town Library");
        SOLUTION.put("application-demo.properties", "library.days=3");
    }

    @Test
    void recordsWhatEachProfileGives(@TempDir Path resources, CapturedOutput output) throws Exception {
        Files.writeString(resources.resolve("application.properties"), BASE);
        Files.writeString(resources.resolve("application-prod.properties"), PROD);

        List<Start> starts = new ArrayList<>();
        for (String profile : List.of("", "prod", "prd")) {
            starts.add(start(profile, resources, output));
        }

        var name = new Held("shop.name", "Corner Books", "application.properties");
        var test = new Held("shop.payments", "test money", "application.properties");
        assertThat(starts)
                .containsExactly(
                        new Start(
                                "",
                                "No active profile set, falling back to 1 default profile: \"default\"",
                                "Corner Books takes test money",
                                List.of(name, test)),
                        new Start(
                                "prod",
                                "The following 1 profile is active: \"prod\"",
                                "Corner Books takes real money",
                                List.of(name, new Held("shop.payments", "real money", "application-prod.properties"))),
                        new Start(
                                "prd",
                                "The following 1 profile is active: \"prd\"",
                                "Corner Books takes test money",
                                List.of(name, test)));
        // Not a word about the profile that has no file.
        assertThat(output).doesNotContain(" WARN ");

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("base", BASE);
        recording.put("prod", PROD);
        recording.put("starts", starts);
        recording.put("settings", Recording.source(ShopSettings.class));
        recording.put("controller", Recording.source(ShopController.class));
        recording.put("solutionBase", SOLUTION.get("application.properties"));
        recording.put("solutionDemo", SOLUTION.get("application-demo.properties"));
        Recording.save("one-profile-for-each-place", recording);
    }

    /** "In depth": the file for no profile, and the last of two profiles. */
    @Test
    void whatElseProfilesDo(@TempDir Path resources) throws Exception {
        Files.writeString(resources.resolve("application.properties"), BASE);
        Files.writeString(resources.resolve("application-default.properties"), "shop.payments=no money");
        Files.writeString(resources.resolve("application-prod.properties"), PROD);
        Files.writeString(resources.resolve("application-fair.properties"), "shop.payments=fair tokens");

        assertThat(shop(resources)).isEqualTo("Corner Books takes no money");
        assertThat(shop(resources, "--spring.profiles.active=prod")).isEqualTo("Corner Books takes real money");
        assertThat(shop(resources, "--spring.profiles.active=prod,fair"))
                .isEqualTo("Corner Books takes fair tokens");
        assertThat(shop(resources, "--spring.profiles.active=fair,prod"))
                .isEqualTo("Corner Books takes real money");
    }

    /** "Now build it": the library of the last lesson lends for 3 days with the profile demo. */
    @Test
    void theSolutionLendsForThreeDaysInTheDemo(@TempDir Path resources) throws Exception {
        for (var file : SOLUTION.entrySet()) {
            Files.writeString(resources.resolve(file.getKey()), file.getValue());
        }
        try (var app = WithResources.start(resources, LibraryApplication.class)) {
            assertThat(Web.get(app, "/library")).isEqualTo("Town Library: loans last 14 days");
        }
        try (var app = WithResources.start(resources, LibraryApplication.class, "--spring.profiles.active=demo")) {
            assertThat(Web.get(app, "/library")).isEqualTo("Town Library: loans last 3 days");
        }
    }

    private static String shop(Path resources, String... arguments) throws Exception {
        try (var app = WithResources.start(resources, ShopApplication.class, arguments)) {
            return Web.get(app, "/shop");
        }
    }

    private static Start start(String profile, Path resources, CapturedOutput output) throws Exception {
        int from = output.getOut().length();
        String[] arguments = profile.isEmpty() ? new String[0] : new String[] {"--spring.profiles.active=" + profile};
        try (var app = WithResources.start(resources, ShopApplication.class, arguments)) {
            // Only the message: in a test, the line is logged under the test runner's name.
            var line = Pattern.compile(": (The following .* profile.*|No active profile.*)")
                    .matcher(output.getOut().substring(from));
            assertThat(line.find()).isTrue();
            var environment = app.getEnvironment();
            return new Start(
                    profile,
                    line.group(1),
                    Web.get(app, "/shop"),
                    List.of(held(environment, "shop.name"), held(environment, "shop.payments")));
        }
    }

    /** The first place Spring looks that has the setting is the one that wins. */
    private static Held held(ConfigurableEnvironment environment, String name) {
        var source = environment.getPropertySources().stream()
                // This one only repeats the others.
                .filter(places -> !places.getName().equals("configurationProperties"))
                .filter(places -> places.containsProperty(name))
                .findFirst()
                .orElseThrow();
        var file = Pattern.compile("\\[([^\\]]+)]").matcher(source.getName());
        assertThat(file.find()).isTrue();
        return new Held(name, environment.getProperty(name), file.group(1));
    }
}
