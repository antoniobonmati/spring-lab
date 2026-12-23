package springlab.readytorun.onefilethatruns;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.jar.JarFile;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringBootVersion;
import springlab.Recording;
import springlab.readytorun.JavaProcess;

/**
 * Runs one application from its folders, as an editor does, and from the jar the Spring Boot
 * plugin built, and records what GET /terms answers each way.
 */
class OneFileThatRunsTest {

    private static final String PACKAGE = "springlab.readytorun.onefilethatruns.";
    private static final Pattern NOT_A_FILE =
            Pattern.compile("java\\.io\\.FileNotFoundException: (.*)");

    /** The status of GET /terms, with its body, or what the log says when it failed. */
    record Answer(int status, String body, String error) {}

    record Jar(String mainClass, String startClass, String terms, String tomcat) {}

    @TempDir
    Path server;

    @Test
    void recordsWhatEachWayOfRunningAnswers() throws Exception {
        Answer fileFromFolders = fromFolders("asfile");
        Answer fileFromJar = fromJar("asfile", "terms-file");
        Answer contentFromFolders = fromFolders("ascontent");
        Answer contentFromJar = fromJar("ascontent", "terms-content");

        String terms = Files.readString(Path.of("src/main/resources/terms.txt"));
        Answer right = new Answer(200, terms, "");
        assertThat(fileFromFolders).isEqualTo(right);
        assertThat(contentFromFolders).isEqualTo(right);
        assertThat(contentFromJar).isEqualTo(right);
        assertThat(fileFromJar.status()).isEqualTo(500);
        assertThat(fileFromJar.error())
                .contains("cannot be resolved to absolute file path")
                .contains("jar:nested:…/shop.jar/!BOOT-INF/classes/!/terms.txt");

        Jar jar = contents("terms-file");
        assertThat(jar.mainClass()).isEqualTo("org.springframework.boot.loader.launch.JarLauncher");
        assertThat(jar.startClass()).isEqualTo(PACKAGE + "asfile.ShopApp");
        assertThat(jar.terms()).isEqualTo("BOOT-INF/classes/terms.txt");
        assertThat(jar.tomcat()).startsWith("BOOT-INF/lib/tomcat-embed-core-");

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("fileFromFolders", fileFromFolders);
        runs.put("fileFromJar", fileFromJar);
        runs.put("contentFromFolders", contentFromFolders);
        runs.put("contentFromJar", contentFromJar);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("mainClass", jar.mainClass());
        recording.put("startClass", jar.startClass());
        recording.put("terms", terms.strip());
        recording.put("file", Recording.source(
                springlab.readytorun.onefilethatruns.asfile.TermsController.class));
        recording.put("content", Recording.source(
                springlab.readytorun.onefilethatruns.ascontent.TermsController.class));
        recording.put("solution", Recording.source(
                springlab.readytorun.onefilethatruns.ascontent.TermsController.class));
        Recording.save("one-file-that-runs", recording);
    }

    /** "java -cp ... ShopApp", with classes and resources as files on disk. */
    private Answer fromFolders(String reading) throws Exception {
        String classpath = System.getProperty("java.class.path");
        try (var app = JavaProcess.start(server, "-cp", classpath, PACKAGE + reading + ".ShopApp")) {
            return answer(app);
        }
    }

    /** "java -jar shop.jar", in a folder that has nothing else. */
    private Answer fromJar(String reading, String classifier) throws Exception {
        copy(classifier);
        try (var app = JavaProcess.start(server, "-jar", "shop.jar")) {
            return answer(app);
        }
    }

    private void copy(String classifier) throws IOException {
        Files.copy(built(classifier), server.resolve("shop.jar"),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    private static Path built(String classifier) {
        return Path.of("target", "ready-to-run-0.0.1-SNAPSHOT-" + classifier + ".jar")
                .toAbsolutePath();
    }

    private static Answer answer(JavaProcess app) throws Exception {
        var response = app.get("/terms");
        if (response.statusCode() == 200) {
            return new Answer(200, response.body(), "");
        }
        app.close();
        var error = NOT_A_FILE.matcher(app.output());
        assertThat(error.find()).as(app.output()).isTrue();
        // The folder the jar is in changes from run to run.
        return new Answer(response.statusCode(), "",
                error.group(1).replaceFirst("jar:nested:.*/shop\\.jar", "jar:nested:…/shop.jar"));
    }

    private static Jar contents(String classifier) throws IOException {
        try (var jar = new JarFile(built(classifier).toFile())) {
            var manifest = jar.getManifest().getMainAttributes();
            List<String> entries = jar.stream().map(java.util.zip.ZipEntry::getName).toList();
            return new Jar(
                    manifest.getValue("Main-Class"),
                    manifest.getValue("Start-Class"),
                    entries.stream().filter(name -> name.endsWith("terms.txt")).findFirst().orElseThrow(),
                    entries.stream().filter(name -> name.contains("tomcat-embed-core"))
                            .findFirst().orElseThrow());
        }
    }
}
