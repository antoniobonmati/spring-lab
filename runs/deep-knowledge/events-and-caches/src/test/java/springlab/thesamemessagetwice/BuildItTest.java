package springlab.thesamemessagetwice;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import springlab.testing.Database;

/** Proves that the "Now build it" solution does what "You are done when" says. */
@ExtendWith(OutputCaptureExtension.class)
class BuildItTest {

    @Test
    void theSecondDeliveryAddsNothing(CapturedOutput output) {
        TheSameMessageTwiceTest.start(Database.empty(), InsertFirst.class, PointsRunner.class)
                .close();
        assertThat(output.getOut()).contains("points: 10");
    }
}
