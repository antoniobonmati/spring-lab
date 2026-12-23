package springlab.whynotjustusenew;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;
import springlab.Recording;
import springlab.Web;

/** Gives Greeter a new need in two programs, one that uses `new` and one that asks. */
class WhyNotNewTest {

    /** The files of one program, before or after Greeter needs a GuestList. */
    record Files(String helloController, String byeController, String greeter) {}

    record Program(Files before, Files after, List<String> answers) {}

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class App {}

    @Test
    void recordsWhichFilesANewNeedChanges() throws Exception {
        Program made = program(
                files(
                        springlab.whynotjustusenew.made.before.HelloController.class,
                        springlab.whynotjustusenew.made.before.ByeController.class,
                        springlab.whynotjustusenew.made.before.Greeter.class),
                files(
                        springlab.whynotjustusenew.made.after.HelloController.class,
                        springlab.whynotjustusenew.made.after.ByeController.class,
                        springlab.whynotjustusenew.made.after.Greeter.class),
                new Class<?>[] {
                    springlab.whynotjustusenew.made.before.HelloController.class,
                    springlab.whynotjustusenew.made.before.ByeController.class
                },
                new Class<?>[] {
                    springlab.whynotjustusenew.made.after.HelloController.class,
                    springlab.whynotjustusenew.made.after.ByeController.class
                });
        Program asked = program(
                files(
                        springlab.whynotjustusenew.asked.before.HelloController.class,
                        springlab.whynotjustusenew.asked.before.ByeController.class,
                        springlab.whynotjustusenew.asked.before.Greeter.class),
                files(
                        springlab.whynotjustusenew.asked.after.HelloController.class,
                        springlab.whynotjustusenew.asked.after.ByeController.class,
                        springlab.whynotjustusenew.asked.after.Greeter.class),
                new Class<?>[] {
                    springlab.whynotjustusenew.asked.before.HelloController.class,
                    springlab.whynotjustusenew.asked.before.ByeController.class,
                    springlab.whynotjustusenew.asked.before.Greeter.class
                },
                new Class<?>[] {
                    springlab.whynotjustusenew.asked.after.HelloController.class,
                    springlab.whynotjustusenew.asked.after.ByeController.class,
                    springlab.whynotjustusenew.asked.after.Greeter.class,
                    springlab.whynotjustusenew.asked.after.GuestList.class
                });

        assertThat(made.after().helloController()).isNotEqualTo(made.before().helloController());
        assertThat(made.after().byeController()).isNotEqualTo(made.before().byeController());
        assertThat(asked.after().helloController()).isEqualTo(asked.before().helloController());
        assertThat(asked.after().byeController()).isEqualTo(asked.before().byeController());

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("made", made);
        recording.put("asked", asked);
        recording.put("solution", Recording.source(springlab.whynotjustusenew.buildit.Greeter.class));
        recording.put("solutionMark", Recording.source(springlab.whynotjustusenew.buildit.Punctuation.class));
        Recording.save("why-not-just-use-new", recording);
    }

    /** With `new` each controller has its own Greeter; asking, both get the same one. */
    @Test
    void theControllersThatAskShareOneGreeter() {
        try (var app = Web.start(
                App.class,
                springlab.whynotjustusenew.asked.after.HelloController.class,
                springlab.whynotjustusenew.asked.after.ByeController.class,
                springlab.whynotjustusenew.asked.after.Greeter.class,
                springlab.whynotjustusenew.asked.after.GuestList.class)) {
            assertThat(greeterOf(app, springlab.whynotjustusenew.asked.after.HelloController.class))
                    .isSameAs(greeterOf(app, springlab.whynotjustusenew.asked.after.ByeController.class));
        }
        try (var app = Web.start(
                App.class,
                springlab.whynotjustusenew.made.after.HelloController.class,
                springlab.whynotjustusenew.made.after.ByeController.class)) {
            assertThat(greeterOf(app, springlab.whynotjustusenew.made.after.HelloController.class))
                    .isNotSameAs(greeterOf(app, springlab.whynotjustusenew.made.after.ByeController.class));
        }
    }

    /** "Now build it": Greeter needs one more thing and the controller is not touched. */
    @Test
    void theSolutionChangesTheAnswerWithTheSameController() throws Exception {
        assertThat(Recording.source(springlab.whynotjustusenew.buildit.HelloController.class))
                .isEqualTo(Recording.source(springlab.whynotjustusenew.asked.after.HelloController.class));
        try (var app = Web.start(
                App.class,
                springlab.whynotjustusenew.buildit.HelloController.class,
                springlab.whynotjustusenew.buildit.Greeter.class,
                springlab.whynotjustusenew.buildit.GuestList.class,
                springlab.whynotjustusenew.buildit.Punctuation.class)) {
            assertThat(Web.get(app, "/hello")).isEqualTo("Hello, Ada and Grace!!");
        }
    }

    private static Object greeterOf(ConfigurableApplicationContext app, Class<?> controller) {
        return ReflectionTestUtils.getField(app.getBean(controller), "greeter");
    }

    private static Files files(Class<?> hello, Class<?> bye, Class<?> greeter) throws Exception {
        return new Files(Recording.source(hello), Recording.source(bye), Recording.source(greeter));
    }

    /** Runs the program before and after: what it answers must not change. */
    private static Program program(Files before, Files after, Class<?>[] first, Class<?>[] then) throws Exception {
        List<String> answers = answers(first);
        assertThat(answers).containsExactly("Hello, Ada and Grace!", "Bye, Ada and Grace!");
        assertThat(answers(then)).isEqualTo(answers);
        return new Program(before, after, answers);
    }

    private static List<String> answers(Class<?>[] classes) throws Exception {
        var all = new Class<?>[classes.length + 1];
        all[0] = App.class;
        System.arraycopy(classes, 0, all, 1, classes.length);
        try (var app = Web.start(all)) {
            return List.of(Web.get(app, "/hello"), Web.get(app, "/bye"));
        }
    }
}
