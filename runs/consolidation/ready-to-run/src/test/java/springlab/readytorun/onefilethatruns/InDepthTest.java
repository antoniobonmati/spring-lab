package springlab.readytorun.onefilethatruns;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import springlab.readytorun.JavaProcess;

/** What "In depth" says about the jar. */
class InDepthTest {

    private static final Path PLAIN = Path.of("target/ready-to-run-0.0.1-SNAPSHOT.jar");
    private static final Path RUNNABLE =
            Path.of("target/ready-to-run-0.0.1-SNAPSHOT-terms-content.jar");

    @TempDir
    Path server;

    @Test
    void theJarWithoutSpringBootsStepDoesNotStart() throws Exception {
        Files.copy(PLAIN, server.resolve("plain.jar"));
        try (var app = JavaProcess.start(server, "-jar", "plain.jar")) {
            assertThat(app.end()).isNotZero();
            assertThat(app.output()).contains("no main manifest attribute");
        }
        try (var jar = new JarFile(PLAIN.toFile())) {
            assertThat(jar.stream()).noneMatch(entry -> entry.getName().endsWith(".jar"));
        }
    }

    @Test
    void aSettingsFileBesideTheJarIsReadToo() throws Exception {
        Files.copy(RUNNABLE, server.resolve("shop.jar"));
        Files.writeString(server.resolve("application.properties"),
                "server.servlet.context-path=/shop\n");
        try (var app = JavaProcess.start(server, "-jar", "shop.jar")) {
            assertThat(app.get("/shop/terms").statusCode()).isEqualTo(200);
        }
    }
}
