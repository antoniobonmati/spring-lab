package springlab.readytorun.stopwithoutlosingwork;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringBootVersion;
import springlab.Recording;

/**
 * Stops an application while the receipt of an order is still being written, for four ways of
 * writing it, and records whether the application waited and whether the receipt was written.
 */
class StopWithoutLosingWorkTest {

    /**
     * "answeredFirst": the customer had an answer before the stop. "status" is what the customer got,
     * 0 for nothing. "waited": the application was still running while the printer said nothing.
     */
    record Run(boolean answeredFirst, int status, boolean waited, boolean written) {}

    @TempDir
    Path folder;

    @Test
    void recordsWhatIsLostWhenTheApplicationStops() throws Exception {
        Run inRequest = run(false, "inrequest");
        Run immediate = run(false, "inrequest", "--server.shutdown=immediate");
        Run sharedPool = run(true, "sharedpool");
        Run async = run(true, "async");

        assertThat(inRequest).isEqualTo(new Run(false, 200, true, true));
        assertThat(immediate).isEqualTo(new Run(false, 0, false, false));
        assertThat(sharedPool).isEqualTo(new Run(true, 202, false, false));
        assertThat(async).isEqualTo(new Run(true, 202, true, true));

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("sharedPool", sharedPool);
        runs.put("async", async);
        runs.put("inRequest", inRequest);
        runs.put("immediate", immediate);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("sharedPool", Recording.source(
                springlab.readytorun.stopwithoutlosingwork.sharedpool.OrderController.class));
        recording.put("async", Recording.source(
                springlab.readytorun.stopwithoutlosingwork.async.BackgroundReceipts.class));
        recording.put("inRequest", Recording.source(
                springlab.readytorun.stopwithoutlosingwork.inrequest.OrderController.class));
        recording.put("receipts", Recording.source(Receipts.class));
        recording.put("solution", Recording.source(
                springlab.readytorun.stopwithoutlosingwork.buildit.Receipts.class));
        recording.put("solutionController", Recording.source(
                springlab.readytorun.stopwithoutlosingwork.buildit.OrderController.class));
        recording.put("solutionApp", Recording.source(
                springlab.readytorun.stopwithoutlosingwork.buildit.ShopApp.class));
        // What the visitor copies must not switch off their database.
        assertThat((String) recording.get("solutionApp")).doesNotContain("DataSource");
        Recording.save("stop-without-losing-work", recording);
    }

    /** "Now build it": stopped while the slow work runs, the application still finishes it. */
    @Test
    void theSolutionFinishesItsWorkBeforeItEnds() throws Exception {
        // This module has a database for another lesson; the visitor's code says nothing of it.
        try (var shop = new Shop(folder, "buildit", "--slow.url=${printer.url}/print",
                "--spring.autoconfigure.exclude="
                        + "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration")) {
            shop.order();
            assertThat(shop.answer()).isEqualTo(202);
            shop.stop();
            assertThat(shop.stillRunning()).isTrue();
            assertThat(shop.app.output()).doesNotContain("Receipt written");
            shop.printer.release();
            shop.app.end();
            assertThat(shop.app.output()).contains("Receipt written for 2 books");
        }
    }

    private Run run(boolean background, String variant, String... settings) throws Exception {
        try (var shop = new Shop(folder, variant, settings)) {
            shop.order();
            // Work in the background: the answer comes while the printer still says nothing.
            int status = background ? shop.answer() : 0;
            boolean answeredFirst = shop.answered();
            shop.stop();
            boolean waited = shop.stillRunning();
            shop.printer.release();
            shop.app.end();
            if (!background) {
                status = shop.answer();
            }
            return new Run(answeredFirst, status, waited, shop.receiptWritten());
        }
    }
}
