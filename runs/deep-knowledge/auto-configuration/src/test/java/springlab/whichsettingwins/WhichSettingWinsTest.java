package springlab.whichsettingwins;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import springlab.Recording;

/** Gives one application the same key in several places and records which of them it uses. */
class WhichSettingWinsTest {

    static final String JAR = "Hello from the jar";
    static final String JAR_PROD = "Hello from the jar's prod file";
    static final String OUTSIDE = "Hello from the file outside";
    static final String VARIABLE = "Hello from the environment";
    static final String ARGUMENT = "Hello from the command line";

    @Test
    void recordsWhichSettingWins() throws Exception {
        var variable = setup();
        variable.variables.put("GREETING", VARIABLE);
        var argument = setup();
        argument.variables.put("GREETING", VARIABLE);
        argument.arguments.add("--greeting=" + ARGUMENT);

        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("files", run(setup()));
        runs.put("variable", run(variable));
        runs.put("argument", run(argument));

        // A plain file outside the jar beats the profile's file inside it.
        assertThat(runs.get("files").sources()).extracting(Launch.Source::value)
                .containsExactly(OUTSIDE, JAR_PROD, JAR);
        assertThat(runs.get("variable").sources()).extracting(Launch.Source::value)
                .containsExactly(VARIABLE, OUTSIDE, JAR_PROD, JAR);
        assertThat(runs.get("argument").sources()).extracting(Launch.Source::value)
                .containsExactly(ARGUMENT, VARIABLE, OUTSIDE, JAR_PROD, JAR);
        assertThat(runs.values()).allSatisfy(
                run -> assertThat(run.logged()).isEqualTo(run.sources().getFirst().value()));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("values", new Values(JAR, JAR_PROD, OUTSIDE, VARIABLE, ARGUMENT));
        recording.put("jarFiles", setup().inJar);
        recording.put("outsideFiles", setup().outside);
        recording.put("greetingLog", Recording.source(GreetingLog.class));
        Recording.save("which-setting-wins", recording);
    }

    record Values(String jar, String jarProd, String outside, String variable, String argument) {}

    /** What one start was given beyond the files, what it logged, and every source of the greeting. */
    record Run(Map<String, String> variables, List<String> arguments, String logged, List<Launch.Source> sources) {}

    private static Run run(Launch.Setup setup) throws Exception {
        var started = Launch.start(setup);
        return new Run(setup.variables, setup.arguments, started.logged(), started.sources());
    }

    /** The three files of the project, with the prod profile on. */
    static Launch.Setup setup() {
        var setup = new Launch.Setup();
        setup.inJar.put("application.properties", "greeting=" + JAR + "\n");
        setup.inJar.put("application-prod.properties", "greeting=" + JAR_PROD + "\n");
        setup.outside.put("application.properties", "greeting=" + OUTSIDE + "\n");
        setup.arguments.add("--spring.profiles.active=prod");
        return setup;
    }
}
