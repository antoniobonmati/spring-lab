package springlab.readytorun.putitinacontainer;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import springlab.readytorun.JavaProcess;

/**
 * Builds an image from a Dockerfile and the jar, runs it on a port of 127.0.0.1, and removes the
 * container and the image again when closed. The names are its own, with the number of this run.
 */
final class Docker implements AutoCloseable {

    private final String name;

    private Docker(String name) {
        this.name = name;
    }

    /** "jarAs" is where the Dockerfile expects the jar, inside the folder it is built in. */
    static Docker build(Path folder, Path dockerfile, Path jar, String jarAs) throws Exception {
        Files.createDirectories(folder.resolve(jarAs).getParent());
        Files.copy(jar, folder.resolve(jarAs), StandardCopyOption.REPLACE_EXISTING);
        Files.copy(dockerfile, folder.resolve("Dockerfile"), StandardCopyOption.REPLACE_EXISTING);
        var image = new Docker("spring-lab-shop-" + ProcessHandle.current().pid());
        run("build", "--quiet", "--tag", image.name, folder.toString());
        return image;
    }

    /** Runs a container with that much memory, and asks it for this path. */
    String ask(String memory, String path, String... inside) throws Exception {
        var command = new ProcessBuilder("docker", "run", "--rm", "--name", name,
                "--memory=" + memory, "--publish", "127.0.0.1::8080", name);
        try (var app = JavaProcess.of(command)) {
            app.port();
            String address = run("port", name, "8080").lines().findFirst().orElseThrow();
            var request = HttpRequest.newBuilder(URI.create("http://" + address + path)).build();
            var response = HttpClient.newHttpClient()
                    .send(request, HttpResponse.BodyHandlers.ofString());
            if (inside.length > 0) {
                List<String> exec = new ArrayList<>(List.of("exec", name));
                exec.addAll(List.of(inside));
                return response.body() + "\n" + run(exec.toArray(String[]::new));
            }
            return response.body();
        } finally {
            run("rm", "--force", name);
        }
    }

    @Override
    public void close() throws Exception {
        run("image", "rm", "--force", name);
    }

    private static String run(String... arguments) throws IOException, InterruptedException {
        List<String> command = new ArrayList<>(List.of("docker"));
        command.addAll(List.of(arguments));
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        // Long enough to fetch the base image the first time.
        if (!process.waitFor(5, TimeUnit.MINUTES)) {
            process.destroyForcibly();
        }
        // "rm" may find that the container removed itself already.
        if (process.waitFor() != 0 && !arguments[0].equals("rm")) {
            throw new IllegalStateException(String.join(" ", command) + "\n" + output);
        }
        return output.strip();
    }
}
