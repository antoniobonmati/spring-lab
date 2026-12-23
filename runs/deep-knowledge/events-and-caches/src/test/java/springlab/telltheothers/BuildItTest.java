package springlab.telltheothers;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.spi.ILoggingEvent;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void bothListenersSayTheyHeardIt() {
        List<ILoggingEvent> logged = new ArrayList<>();
        TellTheOthersTest.start(logged, PriceBoard.class, AuditLog.class, RatesAtStartup.class)
                .close();
        assertThat(logged)
                .extracting(ILoggingEvent::getFormattedMessage)
                .contains("PriceBoard shows the new rates", "AuditLog writes it down");
    }
}
