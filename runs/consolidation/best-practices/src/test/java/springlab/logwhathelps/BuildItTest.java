package springlab.logwhathelps;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import springlab.logwhathelps.buildit.BookApp;

/** Proves that the "Now build it" solution does what "You are done when" says. */
@ExtendWith(OutputCaptureExtension.class)
class BuildItTest {

    @Test
    void theLogSaysWhichBookAndWhy(CapturedOutput output) throws Exception {
        try (var app = Shop.start(List.of(BookApp.class))) {
            assertThat(Shop.post(app, "/books/9/order")).isEqualTo(409);

            assertThat(output).contains("Could not order book 9")
                    .contains("java.lang.IllegalStateException: no copies left");
        }
    }
}
