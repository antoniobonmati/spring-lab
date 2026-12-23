package springlab.readytorun.putitinacontainer;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringBootVersion;
import springlab.Recording;
import tools.jackson.databind.json.JsonMapper;

/**
 * Builds two images of one application, runs each with two amounts of memory and records how large
 * the application says its heap may grow.
 */
class PutItInAContainerTest {

    private static final Path DOCKER = Path.of("src/main/docker");
    private static final Path JAR =
            Path.of("target/ready-to-run-0.0.1-SNAPSHOT-memory.jar");

    record Run(int memoryMb, long heapLimitMb) {}

    @TempDir
    Path folder;

    @Test
    void recordsHowLargeTheHeapMayGrow() throws Exception {
        List<Run> plain = runs("Dockerfile");
        List<Run> percentage = runs("Dockerfile.percentage");

        assertThat(plain).containsExactly(new Run(512, 128), new Run(2048, 512));
        assertThat(percentage).containsExactly(new Run(512, 384), new Run(2048, 1536));

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("plain", plain);
        runs.put("percentage", percentage);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("plain", dockerfile("Dockerfile"));
        recording.put("percentage", dockerfile("Dockerfile.percentage"));
        recording.put("controller", Recording.source(MemoryController.class));
        recording.put("solution", dockerfile("Dockerfile.layered"));
        Recording.save("put-it-in-a-container", recording);
    }

    /** "Now build it", and what "In depth" says about who the application runs as. */
    @Test
    void theSolutionRunsAndNotAsRoot() throws Exception {
        try (var image = Docker.build(folder, DOCKER.resolve("Dockerfile.layered"), JAR,
                "target/shop.jar")) {
            assertThat(image.ask("512m", "/memory", "id"))
                    .contains("\"heapLimitMb\":128")
                    .contains("uid=1000");
        }
        try (var image = Docker.build(folder, DOCKER.resolve("Dockerfile"), JAR, "shop.jar")) {
            assertThat(image.ask("512m", "/memory", "id")).contains("uid=0(root)");
        }
    }

    private List<Run> runs(String dockerfile) throws Exception {
        try (var image = Docker.build(folder, DOCKER.resolve(dockerfile), JAR, "shop.jar")) {
            return List.of(run(image, 512), run(image, 2048));
        }
    }

    private static Run run(Docker image, int memoryMb) throws Exception {
        String answer = image.ask(memoryMb + "m", "/memory");
        long heap = JsonMapper.shared().readTree(answer).get("heapLimitMb").asLong();
        return new Run(memoryMb, heap);
    }

    private static String dockerfile(String name) throws IOException {
        return Files.readString(DOCKER.resolve(name)).strip();
    }
}
