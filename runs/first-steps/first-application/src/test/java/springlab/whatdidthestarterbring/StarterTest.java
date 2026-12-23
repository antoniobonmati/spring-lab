package springlab.whatdidthestarterbring;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.jar.JarFile;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.Recording;

/** Looks at what the one web starter really puts in the program, and records it. */
class StarterTest {

    private static final String STARTER = "spring-boot-starter-webmvc";

    /** Every library the program runs with, on the shelf the lesson shows it on. */
    private static final Map<String, List<String>> SHELVES = new LinkedHashMap<>();

    static {
        SHELVES.put("server", List.of(
                "spring-boot-tomcat", "spring-boot-web-server",
                "tomcat-embed-core", "tomcat-embed-el", "tomcat-embed-websocket"));
        SHELVES.put("web", List.of(
                "spring-boot-http-converter", "spring-boot-servlet", "spring-boot-webmvc",
                "spring-web", "spring-webmvc"));
        SHELVES.put("json", List.of(
                "jackson-annotations", "jackson-core", "jackson-databind", "spring-boot-jackson"));
        SHELVES.put("logging", List.of(
                "commons-logging", "jul-to-slf4j", "log4j-api", "log4j-to-slf4j",
                "logback-classic", "logback-core", "slf4j-api"));
        SHELVES.put("spring", List.of(
                "spring-aop", "spring-beans", "spring-boot", "spring-boot-autoconfigure",
                "spring-context", "spring-core", "spring-expression"));
        SHELVES.put("helpers", List.of(
                "jakarta.annotation-api", "jspecify", "micrometer-commons", "micrometer-observation",
                "snakeyaml"));
        SHELVES.put("starters", List.of(
                "spring-boot-starter", "spring-boot-starter-jackson", "spring-boot-starter-logging",
                "spring-boot-starter-tomcat", "spring-boot-starter-tomcat-runtime", STARTER));
    }

    record Library(String artifactId, String version, boolean boot) {}

    record Shelf(String id, List<String> libraries) {}

    @Test
    void recordsWhatOneStarterBrings() throws Exception {
        List<Library> libraries = runtimeLibraries();
        List<String> names = libraries.stream().map(Library::artifactId).toList();

        // Every library is on one shelf, and on one only.
        assertThat(SHELVES.values().stream().flatMap(List::stream))
                .containsExactlyInAnyOrderElementsOf(names);
        assertThat(names).hasSizeGreaterThan(30);

        // The starters are lists: their jars hold no classes, and all the others do.
        List<String> withoutCode = libraries.stream()
                .filter(library -> !hasClasses(library))
                .map(Library::artifactId)
                .toList();
        assertThat(withoutCode).containsExactlyInAnyOrderElementsOf(SHELVES.get("starters"));

        // You wrote no version, and the Spring Boot libraries all have the parent's.
        assertThat(libraries).filteredOn(Library::boot)
                .allSatisfy(library -> assertThat(library.version()).isEqualTo(SpringBootVersion.getVersion()));
        String dependency = block(Path.of("pom.xml"), "dependency", STARTER);
        assertThat(dependency).doesNotContain("<version>");
        String parent = block(Path.of("../../pom.xml"), "parent", "spring-boot-starter-parent");
        assertThat(parent).contains("<version>" + SpringBootVersion.getVersion() + "</version>");

        List<String> asks = askedForBy(libraries.stream()
                .filter(library -> library.artifactId().equals(STARTER))
                .findFirst()
                .orElseThrow());
        assertThat(asks).contains("spring-boot-starter-jackson", "spring-boot-starter-tomcat");

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("parent", parent);
        recording.put("dependency", dependency);
        recording.put("asks", asks);
        recording.put("total", names.size());
        recording.put("shelves", SHELVES.entrySet().stream()
                .map(shelf -> new Shelf(shelf.getKey(), shelf.getValue()))
                .toList());
        recording.put("solution", Recording.source(BookController.class));
        recording.put("book", book());
        Recording.save("what-did-the-starter-bring", recording);
    }

    /** "Now build it": a record comes back as JSON, with a library nobody asked for by name. */
    private static String book() throws Exception {
        try (var app = new SpringApplicationBuilder(HelloApplication.class).run("--server.address=127.0.0.1", "--server.port=0");
                var http = HttpClient.newHttpClient()) {
            var request = HttpRequest.newBuilder(URI.create(
                            "http://127.0.0.1:" + app.getEnvironment().getProperty("local.server.port") + "/book"))
                    .build();
            var response = http.send(request, HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.headers().firstValue("Content-Type")).hasValue("application/json");
            assertThat(response.body()).isEqualTo("{\"title\":\"Dune\",\"pages\":412}");
            return response.body();
        }
    }

    /** Written by Maven before the tests run; see this module's pom.xml. */
    private static List<Library> runtimeLibraries() throws IOException {
        var line = Pattern.compile("^\\s+([^:\\s]+):([^:]+):jar:([^:]+):(?:compile|runtime)\\b.*");
        return Files.readAllLines(Path.of("target/runtime-libraries.txt")).stream()
                .map(line::matcher)
                .filter(match -> match.matches())
                .map(match -> new Library(
                        match.group(2), match.group(3), match.group(1).equals("org.springframework.boot")))
                .toList();
    }

    private static Path jar(Library library) {
        String file = library.artifactId() + "-" + library.version() + ".jar";
        return Arrays.stream(System.getProperty("java.class.path").split(File.pathSeparator))
                .map(Path::of)
                .filter(path -> path.getFileName().toString().equals(file))
                .findFirst()
                .orElseThrow(() -> new AssertionError(file + " is not on the classpath"));
    }

    private static boolean hasClasses(Library library) {
        try (var jar = new JarFile(jar(library).toFile())) {
            return jar.stream().anyMatch(entry -> entry.getName().endsWith(".class"));
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    /** What a library's own pom.xml asks for, in its order. */
    private static List<String> askedForBy(Library library) throws IOException {
        Path pom = Path.of(jar(library).toString().replaceAll("\\.jar$", ".pom"));
        return Pattern.compile("<dependency>.*?<artifactId>([^<]+)</artifactId>.*?</dependency>", Pattern.DOTALL)
                .matcher(Files.readString(pom))
                .results()
                .map(match -> match.group(1))
                .toList();
    }

    /** One element of a pom.xml, as written there, without the indentation around it. */
    private static String block(Path pom, String element, String artifactId) throws IOException {
        var match = Pattern.compile("(?m)^([ \\t]*)<" + element + ">(?:(?!</" + element + ">).)*?<artifactId>"
                        + artifactId + "</artifactId>.*?</" + element + ">", Pattern.DOTALL)
                .matcher(Files.readString(pom));
        assertThat(match.find()).as("<%s> for %s in %s", element, artifactId, pom).isTrue();
        return match.group().replaceAll("(?m)^" + match.group(1), "").replace("\t", "    ");
    }
}
