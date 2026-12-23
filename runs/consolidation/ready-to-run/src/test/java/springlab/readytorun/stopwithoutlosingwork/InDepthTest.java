package springlab.readytorun.stopwithoutlosingwork;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.autoconfigure.context.LifecycleProperties;
import org.springframework.boot.builder.SpringApplicationBuilder;

/** What "In depth" says about how far the waiting goes. */
class InDepthTest {

    @TempDir
    Path folder;

    @Test
    void theWaitHasALimit() throws Exception {
        try (var app = new SpringApplicationBuilder(
                springlab.readytorun.stopwithoutlosingwork.async.ShopApp.class)
                .run("--server.address=127.0.0.1", "--server.port=0", "--printer.url=unused")) {
            assertThat(app.getBean(LifecycleProperties.class).getTimeoutPerShutdownPhase())
                    .isEqualTo(Duration.ofSeconds(30));
        }
        for (String variant : new String[] {"inrequest", "async"}) {
            try (var shop = new Shop(
                    folder, variant, "--spring.lifecycle.timeout-per-shutdown-phase=1s")) {
                shop.order();
                shop.stop();
                assertThat(shop.stillRunning()).as(variant).isFalse();
                assertThat(shop.receiptWritten()).as(variant).isFalse();
            }
        }
    }

    @Test
    void aKilledApplicationFinishesNothing() throws Exception {
        try (var shop = new Shop(folder, "async")) {
            shop.order();
            assertThat(shop.answer()).isEqualTo(202);
            shop.app.process().destroyForcibly();
            shop.app.end();
            shop.printer.release();
            assertThat(shop.receiptWritten()).isFalse();
        }
    }

    @Test
    void whileItWaitsNoNewRequestGetsIn() throws Exception {
        try (var shop = new Shop(folder, "inrequest")) {
            shop.order();
            var next = HttpRequest.newBuilder(shop.app.url("/orders"))
                    .POST(HttpRequest.BodyPublishers.ofString("1 book"))
                    .build();
            shop.stop();
            shop.app.awaitLine("Commencing graceful shutdown");
            assertThatThrownBy(() -> HttpClient.newHttpClient()
                    .send(next, HttpResponse.BodyHandlers.ofString()))
                    .isInstanceOf(IOException.class);
            shop.printer.release();
            assertThat(shop.answer()).isEqualTo(200);
        }
    }

    @Test
    void withVirtualThreadsTheBackgroundWorkIsOnlyWaitedForWhenYouSaySo() throws Exception {
        String virtual = "--spring.threads.virtual.enabled=true";
        try (var shop = new Shop(folder, "async", virtual)) {
            shop.order();
            shop.stop();
            assertThat(shop.stillRunning()).isFalse();
            assertThat(shop.receiptWritten()).isFalse();
        }
        try (var shop = new Shop(folder, "async", virtual,
                "--spring.task.execution.shutdown.await-termination=true",
                "--spring.task.execution.shutdown.await-termination-period=30s")) {
            shop.order();
            assertThat(shop.answer()).isEqualTo(202);
            shop.stop();
            assertThat(shop.stillRunning()).isTrue();
            shop.printer.release();
            shop.app.end();
            assertThat(shop.receiptWritten()).isTrue();
        }
    }
}
