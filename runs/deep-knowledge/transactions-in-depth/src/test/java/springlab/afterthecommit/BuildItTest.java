package springlab.afterthecommit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import springlab.testing.Database;

/** Proves that the "Now build it" solution does what "You are done when" says. */
@ExtendWith(OutputCaptureExtension.class)
class BuildItTest {

    @Test
    void theNotificationIsThere(CapturedOutput output) {
        AfterTheCommitTest.start(
                        Database.empty(),
                        new ArrayList<>(),
                        new Class<?>[] {Orders.class, NewTransactionListener.class, OrderRunner.class})
                .close();
        assertThat(output.getOut()).contains("notifications: 1");
    }
}
