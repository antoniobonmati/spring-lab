package springlab.logwhathelps;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** Proves what the lesson's "In depth" says. */
@ExtendWith(OutputCaptureExtension.class)
class InDepthTest {

    private static final Logger log = LoggerFactory.getLogger(InDepthTest.class);

    record Payment(int order, String cardNumber) {}

    @Test
    void aPlaceholderForTheExceptionStaysEmpty(CapturedOutput output) {
        try (var app = Shop.start(List.of(ShopApp.class))) {
            log.error("Order {} failed: {}", 7, new IllegalStateException("card expired"));

            assertThat(output).contains("Order 7 failed: {}")
                    .contains("java.lang.IllegalStateException: card expired");
        }
    }

    @Test
    void aLoggedRecordShowsAllItsFields(CapturedOutput output) {
        try (var app = Shop.start(List.of(ShopApp.class))) {
            log.info("Paying {}", new Payment(7, "the-card-number"));

            assertThat(output).contains("Payment[order=7, cardNumber=the-card-number]");
        }
    }

    @Test
    void debugLinesAreNotWrittenUnlessAskedFor(CapturedOutput output) {
        try (var app = Shop.start(List.of(ShopApp.class))) {
            log.debug("hidden detail");
        }
        assertThat(output).doesNotContain("hidden detail");

        try (var app = Shop.start(List.of(ShopApp.class), "logging.level.springlab.logwhathelps=debug")) {
            log.debug("wanted detail");
        }
        assertThat(output).contains("wanted detail");
    }

    @Test
    void whatIsPutInTheMdcIsOnEveryLine(CapturedOutput output) {
        try (var app = Shop.start(List.of(ShopApp.class),
                        "logging.pattern.console=[%X{order}] %msg%n");
                var order = MDC.putCloseable("order", "7")) {
            log.info("first");
            log.info("second");

            assertThat(output).contains("[7] first").contains("[7] second");
        }
    }

    @Test
    void aStructuredLogHasFieldsToSearch(CapturedOutput output) {
        try (var app = Shop.start(List.of(ShopApp.class),
                        "logging.structured.format.console=ecs");
                var order = MDC.putCloseable("order", "7")) {
            log.info("Paying");

            assertThat(output).contains("\"message\":\"Paying\"").contains("\"order\":\"7\"");
        }
        System.clearProperty("CONSOLE_LOG_STRUCTURED_FORMAT");
    }
}
