package springlab.thecallthatskipsthetransaction;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import springlab.thecallthatskipsthetransaction.self.OrderRunner;
import springlab.thecallthatskipsthetransaction.self.OrderService;

/** Proves that the "Now build it" solution does what "You are done when" says. */
@ExtendWith(OutputCaptureExtension.class)
class BuildItTest {

    @Test
    void theAuditLineOutlivesTheFailedOrder(CapturedOutput output) {
        TheCallThatSkipsTheTransactionTest.start(OrderService.class, OrderRunner.class).close();
        assertThat(output.getOut()).contains("order failed: payment refused", "audit lines: 1");
    }
}
