package springlab.readytorun.stopwithoutlosingwork;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import springlab.readytorun.JavaProcess;

/**
 * One order in an application in a process of its own, with the receipt held at the printer. The
 * test says when to stop it and when the printer answers.
 */
final class Shop implements AutoCloseable {

    /** How long an application that does not wait for the work is given to end. */
    private static final int PATIENCE_SECONDS = 6;

    final Printer printer = new Printer();
    final JavaProcess app;
    private final Path folder;
    private CompletableFuture<HttpResponse<String>> customer;

    Shop(Path folder, String variant, String... settings) throws IOException {
        this.folder = Files.createTempDirectory(folder, variant);
        List<String> arguments = new ArrayList<>(List.of(
                "-cp", System.getProperty("java.class.path"),
                "springlab.readytorun.stopwithoutlosingwork." + variant + ".ShopApp",
                "--printer.url=" + printer.url()));
        arguments.addAll(List.of(settings));
        app = JavaProcess.start(this.folder, arguments.toArray(String[]::new));
    }

    /** Sends the order and waits until the printer has it, and holds it. */
    void order() throws Exception {
        var request = HttpRequest.newBuilder(app.url("/orders"))
                .POST(HttpRequest.BodyPublishers.ofString("2 books"))
                .build();
        customer = HttpClient.newHttpClient()
                .sendAsync(request, HttpResponse.BodyHandlers.ofString());
        printer.awaitOrder();
    }

    /** The customer's status, or 0 when the connection closed with no answer. */
    int answer() throws Exception {
        try {
            return customer.get(30, TimeUnit.SECONDS).statusCode();
        } catch (java.util.concurrent.ExecutionException closed) {
            return 0;
        }
    }

    boolean answered() {
        return customer.isDone();
    }

    /** What a platform does to stop an application: SIGTERM. */
    void stop() {
        // Through the handle, so that what it writes from now on can still be read.
        app.process().toHandle().destroy();
    }

    /** True when the process is still running although it was given time to end. */
    boolean stillRunning() throws InterruptedException {
        return !app.process().waitFor(PATIENCE_SECONDS, TimeUnit.SECONDS);
    }

    boolean receiptWritten() {
        return Files.exists(folder.resolve("receipt.txt"));
    }

    @Override
    public void close() throws InterruptedException {
        printer.close();
        app.close();
    }
}
