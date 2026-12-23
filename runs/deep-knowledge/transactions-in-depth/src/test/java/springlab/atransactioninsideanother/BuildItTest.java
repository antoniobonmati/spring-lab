package springlab.atransactioninsideanother;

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
    void theOrderStaysOnOneConnection(CapturedOutput output) {
        ATransactionInsideAnotherTest.start(
                        App.class,
                        Database.empty(),
                        new Class<?>[] {Orders.class, NestedPoints.class, OrderRunner.class},
                        "--logging.level.org.springframework.jdbc.support.JdbcTransactionManager=debug")
                .close();

        assertThat(output.getOut()).contains("orders 1, points 0").containsOnlyOnce("Acquired Connection");
    }
}
