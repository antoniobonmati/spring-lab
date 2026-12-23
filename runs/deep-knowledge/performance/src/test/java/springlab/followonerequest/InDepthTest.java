package springlab.followonerequest;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.micrometer.tracing.autoconfigure.TracingProperties;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.followonerequest.stock.StockApp;
import springlab.followonerequest.stock.StockController;

/** Proves what the lesson's "In depth" says. */
@ExtendWith(OutputCaptureExtension.class)
class InDepthTest {

    private static final String TRACE = "4bf92f3577b34da6a3ce929d0e0e4736";

    private static ConfigurableApplicationContext start(
            List<FollowOneRequestTest.Ended> ended, String... more) {
        return new SpringApplicationBuilder(StockApp.class)
                .sources(StockController.class)
                .initializers(context -> context.getBeanFactory()
                        .registerSingleton("spans", new FollowOneRequestTest.Collector("stock", ended)))
                .run(more);
    }

    private static String[] local() {
        return new String[] {
            "--server.address=127.0.0.1",
            "--server.port=0",
            "--spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration"
        };
    }

    @Test
    void oneRequestInTenIsRecordedByDefault() {
        try (var app = start(new CopyOnWriteArrayList<>(), local())) {
            assertThat(app.getBean(TracingProperties.class).getSampling().getProbability())
                    .isEqualTo(0.1f);
        }
    }

    @Test
    void theTraceOfTheCallerIsContinued() {
        List<FollowOneRequestTest.Ended> ended = new CopyOnWriteArrayList<>();
        try (var app = start(ended, FollowOneRequestTest.settings())) {
            FollowOneRequestTest.get(
                    FollowOneRequestTest.port(app), "/stock", "traceparent", "00-" + TRACE + "-00f067aa0ba902b7-01");
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
            while (ended.isEmpty()) {
                assertThat(System.nanoTime()).isLessThan(deadline);
                Thread.onSpinWait();
            }

            assertThat(ended).singleElement().extracting(FollowOneRequestTest.Ended::trace).isEqualTo(TRACE);
        }
    }

    @Test
    void aRequestThatIsNotRecordedStillHasIdsInItsLog(CapturedOutput output) {
        List<FollowOneRequestTest.Ended> ended = new CopyOnWriteArrayList<>();
        var settings = FollowOneRequestTest.settings();
        // The last setting of settings() is the one that records every request.
        settings[settings.length - 1] = "--management.tracing.sampling.probability=0";
        try (var app = start(ended, settings)) {
            FollowOneRequestTest.get(FollowOneRequestTest.port(app), "/stock");
        } // closing waits for the request to end

        assertThat(ended).isEmpty();
        assertThat(BuildItTest.traceOf(output.getOut(), "stock asked")).hasSize(32);
    }
}
