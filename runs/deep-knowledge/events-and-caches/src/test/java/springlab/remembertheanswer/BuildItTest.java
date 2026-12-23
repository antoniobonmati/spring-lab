package springlab.remembertheanswer;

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
    void thePriceAfterTheSaleIsTheNewOne(CapturedOutput output) {
        RememberTheAnswerTest.start(Database.empty(), Prices.class, EvictAfterCommit.class, PriceRunner.class)
                .close();
        assertThat(output.getOut()).contains("price now: 8");
    }
}
