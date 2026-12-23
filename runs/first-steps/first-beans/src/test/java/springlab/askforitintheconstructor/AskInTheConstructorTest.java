package springlab.askforitintheconstructor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
import org.springframework.test.util.ReflectionTestUtils;
import springlab.Recording;
import springlab.Web;
import springlab.askforitintheconstructor.app.Greeter;
import springlab.askforitintheconstructor.app.GuestList;
import springlab.askforitintheconstructor.app.HelloApplication;
import springlab.askforitintheconstructor.app.HelloController;

/** Runs a program without a single `new` for its own classes and records who was made when. */
@ExtendWith(OutputCaptureExtension.class)
class AskInTheConstructorTest {

    @Test
    void recordsThatWhatIsNeededIsMadeFirst(CapturedOutput output) throws Exception {
        List<String> printed;
        String answer;
        try (var app = Web.start(HelloApplication.class)) {
            printed = output.getOut().lines().filter(line -> line.endsWith(" made")).toList();
            answer = Web.get(app, "/hello");

            // The controller got the very object Spring keeps.
            assertThat(ReflectionTestUtils.getField(app.getBean(HelloController.class), "greeter"))
                    .isSameAs(app.getBean(Greeter.class));
        }
        assertThat(printed).containsExactly("GuestList made", "Greeter made", "HelloController made");
        assertThat(answer).isEqualTo("Hello, Ada and Grace!");

        for (Class<?> type : List.of(HelloController.class, Greeter.class, GuestList.class)) {
            assertThat(Recording.source(type)).doesNotContain("Autowired", "new " + type.getSimpleName());
        }

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("printed", printed);
        recording.put("answer", answer);
        recording.put("controller", Recording.source(HelloController.class));
        recording.put("greeter", Recording.source(Greeter.class));
        recording.put("guestList", Recording.source(GuestList.class));
        recording.put("solution", Recording.source(springlab.askforitintheconstructor.buildit.Farewell.class));
        recording.put(
                "solutionController",
                Recording.source(springlab.askforitintheconstructor.buildit.HelloController.class));
        Recording.save("ask-for-it-in-the-constructor", recording);
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class App {}

    /** "In depth": no bean for what a constructor asks for, no application. */
    @Test
    void itDoesNotStartWhenSpringHasNoGreeter() {
        assertThatThrownBy(() -> Web.start(App.class, HelloController.class, GuestList.class))
                .hasMessageContaining("No qualifying bean of type")
                .hasMessageContaining("Greeter");
    }

    /** "Now build it": /bye says goodbye to the same guests, and /hello still answers. */
    @Test
    void theSolutionAnswersAtBothAddresses() throws Exception {
        try (var app = Web.start(springlab.askforitintheconstructor.buildit.HelloApplication.class)) {
            assertThat(Web.get(app, "/bye")).isEqualTo("Bye, Ada and Grace!");
            assertThat(Web.get(app, "/hello")).isEqualTo("Hello, Ada and Grace!");
        }
    }
}
