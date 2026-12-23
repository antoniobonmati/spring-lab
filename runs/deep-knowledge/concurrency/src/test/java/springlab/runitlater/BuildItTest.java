package springlab.runitlater;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import springlab.runitlater.buildit.App;
import springlab.runitlater.buildit.SignUps;
import springlab.runitlater.buildit.Welcome;
import springlab.testing.Database;

/** Proves that the "Now build it" solution does what "You are done when" says. */
@ExtendWith(OutputCaptureExtension.class)
class BuildItTest {

    /** The solution's application.properties: two threads, and room for two more calls. */
    static final List<String> SMALL_POOL = List.of(
            "spring.task.execution.pool.core-size=2",
            "spring.task.execution.pool.max-size=2",
            "spring.task.execution.pool.queue-capacity=2");

    @Test
    void fourMailsAreSentOnTaskThreadsAndTheFifthIsRefused(CapturedOutput output) {
        try (var app = new SpringApplicationBuilder(App.class, Welcome.class, SignUps.class)
                .run(Database.empty()
                        .settings(SMALL_POOL.stream().map("--"::concat).toArray(String[]::new)))) {
            assertThat(output.getOut()).contains("mail 5 refused");
            // The four that were taken are sent by the pool's two threads.
            while (output.getOut().split("mail \\d sent", -1).length < 5) {
                Thread.onSpinWait();
            }
            assertThat(output.getOut())
                    .containsPattern("\\[\\s*task-1\\].*mail \\d sent")
                    .containsPattern("\\[\\s*task-2\\].*mail \\d sent")
                    .doesNotContain("mail 5 sent");
        }
    }
}
