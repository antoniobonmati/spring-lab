package springlab.letspringcreateit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.test.util.ReflectionTestUtils;
import springlab.Recording;
import springlab.Web;

/** Runs the greeting before and after Greeter gets @Component, and counts the Greeters made. */
@ExtendWith(OutputCaptureExtension.class)
class LetSpringCreateItTest {

    private static final String MADE = "A Greeter was made";

    /** What one version did: its own objects that Spring keeps, what it printed, what it answered. */
    record Version(String greeter, List<String> kept, List<String> printed, String answer) {}

    @Test
    void recordsOneGreeterBeforeTheAnnotationAndTwoAfter(CapturedOutput output) throws Exception {
        Version before = run(
                output,
                springlab.letspringcreateit.plain.HelloApplication.class,
                springlab.letspringcreateit.plain.Greeter.class);
        Version after = run(
                output,
                springlab.letspringcreateit.component.HelloApplication.class,
                springlab.letspringcreateit.component.Greeter.class);

        assertThat(before.kept()).containsExactly("HelloApplication", "HelloController");
        assertThat(before.printed()).containsExactly(MADE);
        assertThat(after.kept()).containsExactly("Greeter", "HelloApplication", "HelloController");
        assertThat(after.printed()).containsExactly(MADE, MADE);
        assertThat(after.answer()).isEqualTo(before.answer()).isEqualTo("Hello, Ada and Grace!");

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("before", before);
        recording.put("after", after);
        recording.put("controller", Recording.source(springlab.letspringcreateit.component.HelloController.class));
        recording.put("solution", Recording.source(springlab.letspringcreateit.buildit.Farewell.class));
        Recording.save("let-spring-create-it", recording);
    }

    @Test
    void theControllerUsesTheGreeterItMadeNotTheOneSpringKeeps() throws Exception {
        try (var app = Web.start(springlab.letspringcreateit.component.HelloApplication.class)) {
            var controller = app.getBean(springlab.letspringcreateit.component.HelloController.class);

            assertThat(ReflectionTestUtils.getField(controller, "greeter"))
                    .isNotSameAs(app.getBean(springlab.letspringcreateit.component.Greeter.class));
        }
    }

    /** "In depth": a controller has been a bean all along. */
    @Test
    void restControllerIncludesComponent() {
        assertThat(AnnotatedElementUtils.hasAnnotation(
                        springlab.letspringcreateit.component.HelloController.class, Component.class))
                .isTrue();
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class App {}

    /** "Now build it": the line appears once, with no request and nothing that uses the class. */
    @Test
    void theSolutionIsMadeOnceAtStartUp(CapturedOutput output) {
        try (var app = Web.start(App.class, springlab.letspringcreateit.buildit.Farewell.class)) {
            assertThat(output.getOut().lines().filter("A Farewell was made"::equals)).hasSize(1);
        }
    }

    private static Version run(CapturedOutput output, Class<?> application, Class<?> greeter) throws Exception {
        int start = output.getOut().length();
        try (var app = Web.start(application)) {
            // Counted before any request: they are all made while the application starts.
            List<String> atStartUp = printed(output, start);
            String answer = Web.get(app, "/hello");
            Web.get(app, "/hello");
            assertThat(printed(output, start)).isEqualTo(atStartUp);
            return new Version(Recording.source(greeter), kept(app, application), atStartUp, answer);
        }
    }

    private static List<String> printed(CapturedOutput output, int start) {
        return output.getOut().substring(start).lines().filter(MADE::equals).toList();
    }

    /** The names of the lesson's own classes that Spring holds an object of. */
    private static List<String> kept(ConfigurableApplicationContext app, Class<?> application) {
        return Arrays.stream(app.getBeanDefinitionNames())
                .map(app::getType)
                .filter(type -> type.getPackageName().equals(application.getPackageName()))
                .map(type -> type.getSimpleName().replaceFirst("\\$\\$.*", ""))
                .sorted()
                .toList();
    }
}
