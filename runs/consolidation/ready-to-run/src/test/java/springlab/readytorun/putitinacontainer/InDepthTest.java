package springlab.readytorun.putitinacontainer;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import springlab.readytorun.JavaProcess;

/** What "In depth" says about the layers of a jar. */
class InDepthTest {

    @TempDir
    Path folder;

    @Test
    void theLibrariesAndYourClassesAreExtractedApart() throws Exception {
        Path jar = Path.of("target/ready-to-run-0.0.1-SNAPSHOT-memory.jar").toAbsolutePath();
        Files.copy(jar, folder.resolve("shop.jar"));
        var command = new ProcessBuilder(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Djarmode=tools", "-jar", "shop.jar",
                "extract", "--layers", "--destination", "extracted");
        try (var tools = JavaProcess.of(command.directory(folder.toFile()))) {
            assertThat(tools.end()).as(tools.output()).isZero();
        }
        Path extracted = folder.resolve("extracted");
        assertThat(extracted.resolve("dependencies/lib")).isDirectoryContaining(
                file -> file.getFileName().toString().startsWith("tomcat-embed-core-"));
        try (var thin = new java.util.jar.JarFile(
                extracted.resolve("application/shop.jar").toFile())) {
            assertThat(thin.stream().map(java.util.zip.ZipEntry::getName))
                    .anyMatch(name -> name.endsWith("putitinacontainer/MemoryController.class"))
                    .noneMatch(name -> name.endsWith(".jar"));
        }
    }
}
