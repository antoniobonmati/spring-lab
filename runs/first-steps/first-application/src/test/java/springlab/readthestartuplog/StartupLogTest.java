package springlab.readthestartuplog;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringBootVersion;
import springlab.Recording;

/** Starts the new project twice, as when a copy is still running, and records both logs. */
class StartupLogTest {

    /** One entry of the log: the report of a failure takes several lines of text. */
    record Entry(String level, String from, String message) {}

    /** A console line: time, level, process, application, thread, who wrote it, message. */
    private static final Pattern LINE = Pattern.compile(
            "(?<time>\\d{4}-\\S+)(?<level>\\s+\\w+ )(?<pid>\\d+)(?<middle> --- \\[hello] \\[[^]]*] )"
                    + "(?<from>\\S+)(?<gap>\\s*: )(?<message>.*)");

    private static final String SOLUTION = "server.port=8081";

    /** A copy of the program in its own Java process, and what it printed while starting. */
    record Copy(Process process, String log) implements AutoCloseable {

        @Override
        public void close() throws InterruptedException {
            process.destroy();
            process.waitFor();
        }
    }

    @Test
    void recordsTheLogOfAFirstAndASecondCopy() throws Exception {
        int port = freePort();
        String firstLog;
        String secondLog;
        try (var first = start("--server.port=" + port)) {
            firstLog = first.log();
            try (var second = start("--server.port=" + port)) {
                secondLog = second.log();
                // The second program ends by itself, with an error.
                assertThat(second.process().waitFor()).isEqualTo(1);
            }
            // The first copy does not notice: it still answers.
            assertThat(first.process().isAlive()).isTrue();
            assertThat(status(port)).isEqualTo(404);
        }

        List<Entry> first = entries(firstLog, port);
        List<Entry> second = entries(secondLog, port);

        assertThat(first).extracting(Entry::level).containsOnly("INFO");
        assertThat(first).extracting(Entry::message)
                .contains(
                        "Tomcat initialized with port 8080 (http)",
                        "Tomcat started on port 8080 (http) with context path '/'");
        assertThat(first.getLast().message()).startsWith("Started HelloApplication in ");

        // The second copy gets as far as preparing the server, and never says it started.
        assertThat(second).extracting(Entry::message)
                .contains("Tomcat initialized with port 8080 (http)")
                .noneMatch(message -> message.startsWith("Tomcat started") || message.startsWith("Started "));
        assertThat(second).extracting(Entry::level).contains("WARN", "ERROR");
        assertThat(second.getLast().message())
                .contains("APPLICATION FAILED TO START", "Port 8080 was already in use.", "Action:");

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("banner", banner(firstLog));
        recording.put("first", first);
        recording.put("second", second);
        recording.put("wholeLine", wholeLine(firstLog, "Tomcat started", port));
        recording.put("application", Recording.source(HelloApplication.class));
        recording.put("solution", SOLUTION);
        Recording.save("read-the-startup-log", recording);
    }

    /** "Now build it": with the line in application.properties, a second copy starts beside the first. */
    @Test
    void theSolutionLetsASecondCopyStart(@TempDir Path folder) throws Exception {
        int port = freePort();
        try (var first = start("--server.port=" + port)) {
            int other = freePort();
            Files.writeString(folder.resolve("application.properties"), SOLUTION.replace("8081", "" + other));
            try (var second = start("--spring.config.additional-location=" + folder.toUri())) {
                assertThat(second.log()).contains("Tomcat started on port " + other + " ");
                assertThat(status(port)).isEqualTo(404);
                assertThat(status(other)).isEqualTo(404);
            }
        }
    }

    /**
     * Runs main in a new process, as the new project does: its application.properties gives it the
     * name hello. Returns once it has started, or once it has ended.
     */
    private static Copy start(String argument) throws IOException {
        var process = new ProcessBuilder(
                        Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                        "-cp",
                        System.getProperty("java.class.path"),
                        HelloApplication.class.getName(),
                        argument,
                        "--server.address=127.0.0.1",
                        "--spring.application.name=hello",
                        "--spring.output.ansi.enabled=never")
                .redirectErrorStream(true)
                .start();
        var log = new StringBuilder();
        var output = process.inputReader();
        for (String line = output.readLine(); line != null; line = output.readLine()) {
            log.append(line).append('\n');
            if (line.contains("Started HelloApplication in ")) {
                break;
            }
        }
        return new Copy(process, log.toString());
    }

    private static int freePort() throws IOException {
        try (var socket = new ServerSocket(0, 0, InetAddress.getByName("127.0.0.1"))) {
            return socket.getLocalPort();
        }
    }

    private static int status(int port) throws Exception {
        var address = URI.create("http://127.0.0.1:" + port + "/");
        try (var http = HttpClient.newHttpClient()) {
            return http.send(HttpRequest.newBuilder(address).build(), HttpResponse.BodyHandlers.discarding())
                    .statusCode();
        }
    }

    /** The drawing Spring Boot prints first, up to the line with its version. */
    private static List<String> banner(String log) {
        List<String> lines = new ArrayList<>(log.lines()
                .takeWhile(line -> !LINE.matcher(line).matches())
                .map(String::stripTrailing)
                .toList());
        lines.removeIf(String::isEmpty);
        assertThat(lines.getLast()).contains(":: Spring Boot ::", SpringBootVersion.getVersion());
        return lines;
    }

    private static List<Entry> entries(String log, int port) {
        List<Entry> entries = new ArrayList<>();
        for (String line : log.lines().toList()) {
            var match = LINE.matcher(line);
            if (match.matches()) {
                String from = match.group("from");
                entries.add(new Entry(
                        match.group("level").strip(),
                        from.substring(from.lastIndexOf('.') + 1),
                        match.group("message")));
            } else if (!entries.isEmpty()) {
                Entry last = entries.removeLast();
                entries.add(new Entry(last.level(), last.from(), last.message() + "\n" + line));
            }
        }
        return entries.stream()
                .map(entry -> new Entry(entry.level(), entry.from(), steady(entry.message().strip(), port)))
                .toList();
    }

    /** Leaves out what changes from one start to the next, and writes the test's port as 8080. */
    private static String steady(String message, int port) {
        return message.replaceAll("using Java \\S+ with PID \\d+ \\(.*\\)", "using Java … with PID … (…)")
                .replaceAll("completed in \\d+ ms", "completed in … ms")
                .replaceAll("in [\\d.]+ seconds \\(process running for [\\d.]+\\)",
                        "in … seconds (process running for …)")
                .replaceAll("\\b" + port + "\\b", "8080");
    }

    /** One line with all its parts, as the console showed it. */
    private static String wholeLine(String log, String message, int port) {
        var match = log.lines()
                .map(LINE::matcher)
                .filter(line -> line.matches() && line.group("message").startsWith(message))
                .findFirst()
                .orElseThrow();
        return "‹time›" + match.group("level") + "‹process›" + match.group("middle") + match.group("from")
                + match.group("gap") + steady(match.group("message"), port);
    }
}
