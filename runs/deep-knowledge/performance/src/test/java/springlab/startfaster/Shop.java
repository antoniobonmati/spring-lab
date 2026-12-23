package springlab.startfaster;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.stream.Stream;
import springlab.startfasterprobe.Probe;
import springlab.testing.Jvm;

/**
 * The shop packaged in jars and started in a JVM of its own. A JDK AOT cache only takes classes
 * from jars, so every folder of classes of the test's classpath is packed into one.
 */
final class Shop {

    private static final String SHARED =
            "org.springframework.boot.SpringApplication source: shared objects file";

    /** What a start said: the probe's lines, whether it got to the end, and all it printed. */
    record Start(int exitCode, Map<String, String> probe, boolean fromCache, String output) {}

    final Path directory;
    private final String classpath;
    /** The jar with the shop's own classes. */
    Path app;

    Shop(Path directory) {
        this.directory = directory;
        var jars = new ArrayList<String>();
        for (String entry : System.getProperty("java.class.path").split(File.pathSeparator)) {
            Path path = Path.of(entry);
            if (!Files.isDirectory(path)) {
                jars.add(entry);
            } else if (entry.endsWith("test-classes")) {
                // Only the probe: the tests are no part of the shop.
                jars.add(jar(path, "springlab/startfasterprobe", "probe-" + jars.size()).toString());
            } else {
                Path jar = jar(path, "", "classes-" + jars.size());
                if (Files.exists(path.resolve("springlab/startfaster/App.class"))) app = jar;
                jars.add(jar.toString());
            }
        }
        this.classpath = String.join(File.pathSeparator, jars);
    }

    private Path jar(Path classes, String only, String name) {
        Path jar = directory.resolve(name + ".jar");
        Path from = classes.resolve(only);
        try (var out = new JarOutputStream(Files.newOutputStream(jar));
                Stream<Path> files = Files.exists(from) ? Files.walk(from) : Stream.empty()) {
            // Folders have entries of their own: without them, component scanning finds nothing.
            for (Path file : files.sorted().toList()) {
                if (file.equals(classes)) continue;
                String entry = classes.relativize(file).toString().replace(File.separatorChar, '/');
                boolean folder = Files.isDirectory(file);
                out.putNextEntry(new JarEntry(folder ? entry + "/" : entry));
                if (!folder) Files.copy(file, out);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return jar;
    }

    Start start(List<String> options, String... arguments) {
        var all = new ArrayList<>(options);
        all.add("-Xlog:class+load:stdout:none");
        var settings = new ArrayList<>(List.of("--server.address=127.0.0.1", "--server.port=0"));
        settings.addAll(List.of(arguments));
        try (var jvm = Jvm.start(all, classpath, Probe.class.getName(), settings.toArray(String[]::new))) {
            int exitCode = jvm.waitForExit();
            var probe = new LinkedHashMap<String, String>();
            jvm.output().lines()
                    .filter(line -> line.startsWith("probe "))
                    .map(line -> line.substring("probe ".length()).split("=", 2))
                    .forEach(pair -> probe.put(pair[0], pair[1]));
            return new Start(
                    exitCode, probe, jvm.output().lines().anyMatch(line -> line.contains(SHARED)), jvm.output());
        }
    }

    /** The options of a training run that leaves the cache in this file. */
    static List<String> training(String cache) {
        return List.of("-XX:AOTCacheOutput=" + cache, "-Dspring.context.exit=onRefresh");
    }

    /** A training run: it starts, stops and leaves a cache of the classes it used. */
    void train(Path cache, String... arguments) {
        var settings = new ArrayList<>(List.of("--server.address=127.0.0.1", "--server.port=0"));
        settings.addAll(List.of(arguments));
        try (var jvm = Jvm.start(
                training(cache.toString()),
                classpath,
                Probe.class.getName(),
                settings.toArray(String[]::new))) {
            if (jvm.waitForExit() != 0 || !Files.exists(cache)) {
                throw new IllegalStateException(jvm.output());
            }
        }
    }
}
