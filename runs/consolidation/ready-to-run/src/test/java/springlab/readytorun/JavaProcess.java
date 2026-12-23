package springlab.readytorun;

import java.io.BufferedReader;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/** An application in a process of its own, started with the command a terminal would use. */
public final class JavaProcess implements AutoCloseable {

    private static final Pattern PORT = Pattern.compile("Tomcat started on port (\\d+)");
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    private final Process process;
    private final List<String> lines = new CopyOnWriteArrayList<>();
    private final CompletableFuture<Integer> port = new CompletableFuture<>();
    private final Thread reader;

    private JavaProcess(Process process) {
        this.process = process;
        this.reader = Thread.ofVirtual().start(this::read);
    }

    /** Runs "java" with these arguments in that directory, on a free port of 127.0.0.1. */
    public static JavaProcess start(Path directory, String... arguments) throws IOException {
        List<String> command = new ArrayList<>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        command.addAll(List.of(arguments));
        command.add("--server.address=127.0.0.1");
        command.add("--server.port=0");
        return of(new ProcessBuilder(command).directory(directory.toFile()));
    }

    /** Any command whose output is that of an application: "java", or "docker run". */
    public static JavaProcess of(ProcessBuilder command) throws IOException {
        return new JavaProcess(command.redirectErrorStream(true).start());
    }

    private void read() {
        try (BufferedReader output = process.inputReader(StandardCharsets.UTF_8)) {
            output.lines().forEach(line -> {
                synchronized (lines) {
                    lines.add(line);
                    lines.notifyAll();
                }
                var started = PORT.matcher(line);
                if (started.find()) {
                    port.complete(Integer.parseInt(started.group(1)));
                }
            });
        } catch (IOException | java.io.UncheckedIOException closed) {
            // The process ended.
        }
        port.completeExceptionally(new IllegalStateException(output()));
    }

    /** The port the web server says it listens on, once it has started. */
    public int port() throws Exception {
        return port.get(60, TimeUnit.SECONDS);
    }

    /** The address of this path, once the web server says it has started. */
    public URI url(String path) throws Exception {
        return URI.create("http://127.0.0.1:" + port() + path);
    }

    public HttpResponse<String> get(String path) throws Exception {
        var request = HttpRequest.newBuilder(url(path)).timeout(Duration.ofSeconds(20)).build();
        return HTTP.send(request, HttpResponse.BodyHandlers.ofString());
    }

    /** Waits until the process writes a line with this text. */
    public void awaitLine(String text) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
        synchronized (lines) {
            while (lines.stream().noneMatch(line -> line.contains(text))) {
                long left = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime());
                if (left <= 0) {
                    throw new IllegalStateException("Never wrote \"" + text + "\":\n" + output());
                }
                lines.wait(left);
            }
        }
    }

    public Process process() {
        return process;
    }

    /** Everything the process wrote; complete once it has ended. */
    public String output() {
        return String.join("\n", lines);
    }

    /** Waits for the process to end by itself, and for the last of its output. */
    public int end() throws InterruptedException {
        if (!process.waitFor(60, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Still running:\n" + output());
        }
        reader.join();
        return process.exitValue();
    }

    @Override
    public void close() throws InterruptedException {
        process.destroy();
        if (!process.waitFor(20, TimeUnit.SECONDS)) {
            process.destroyForcibly().waitFor();
        }
        reader.join();
    }
}
