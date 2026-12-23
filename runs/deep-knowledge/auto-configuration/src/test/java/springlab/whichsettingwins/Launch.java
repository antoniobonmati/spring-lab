package springlab.whichsettingwins;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.core.env.PropertySource;

/**
 * Starts the application in a JVM of its own, the only way to give it environment variables, files
 * packaged in a jar and files in the directory it is started from.
 */
final class Launch {

    /** The files, variables and arguments the application is started with. */
    static final class Setup {
        final Map<String, String> inJar = new LinkedHashMap<>();
        final Map<String, String> outside = new LinkedHashMap<>();
        final Map<String, String> variables = new LinkedHashMap<>();
        final List<String> jvm = new ArrayList<>();
        final List<String> arguments = new ArrayList<>();
        final List<Class<?>> classes = new ArrayList<>(List.of(App.class, GreetingLog.class));
    }

    /** A property source that has the greeting, as the environment names it. */
    record Source(String name, String value) {}

    /** The greeting the application logged, and every source that had one, strongest first. */
    record Started(String logged, List<Source> sources) {}

    static Started start(Setup setup) throws Exception {
        Path directory = Files.createTempDirectory("which-setting-wins");
        try {
            Path jar = directory.resolve("packaged.jar");
            try (var out = new JarOutputStream(Files.newOutputStream(jar))) {
                for (var file : setup.inJar.entrySet()) {
                    out.putNextEntry(new JarEntry(file.getKey()));
                    out.write(file.getValue().getBytes(StandardCharsets.UTF_8));
                }
            }
            for (var file : setup.outside.entrySet()) {
                Files.writeString(directory.resolve(file.getKey()), file.getValue());
            }
            List<String> command = new ArrayList<>();
            command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
            command.addAll(setup.jvm);
            command.add("-cp");
            command.add(jar + System.getProperty("path.separator") + System.getProperty("java.class.path"));
            command.add(Launch.class.getName());
            command.add(String.join(",", setup.classes.stream().map(Class::getName).toList()));
            command.addAll(setup.arguments);
            var builder = new ProcessBuilder(command).directory(directory.toFile()).redirectErrorStream(true);
            // Nothing of this machine's environment may decide the run.
            builder.environment().clear();
            builder.environment().putAll(setup.variables);
            var process = builder.start();
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            assertThat(process.waitFor(1, TimeUnit.MINUTES)).isTrue();
            assertThat(process.exitValue()).as(output).isZero();
            return read(output);
        } finally {
            delete(directory);
        }
    }

    private static Started read(String output) {
        String logged = null;
        List<Source> sources = new ArrayList<>();
        for (String line : output.lines().toList()) {
            if (line.startsWith("greeting = ")) {
                logged = line.substring("greeting = ".length());
            } else if (line.startsWith("source\t")) {
                String[] parts = line.split("\t");
                sources.add(new Source(parts[1], parts[2]));
            }
        }
        return new Started(logged, sources);
    }

    /** Runs in the child JVM: starts the application and prints where the greeting could come from. */
    public static void main(String[] args) throws ClassNotFoundException {
        List<Class<?>> classes = new ArrayList<>();
        for (String name : args[0].split(",")) {
            classes.add(Class.forName(name));
        }
        var app = new SpringApplicationBuilder(classes.toArray(Class[]::new)).web(WebApplicationType.NONE);
        try (var context = app.run(java.util.Arrays.copyOfRange(args, 1, args.length))) {
            for (PropertySource<?> source : context.getEnvironment().getPropertySources()) {
                // "configurationProperties" is a view over all the others.
                if (!source.getName().equals("configurationProperties") && source.containsProperty("greeting")) {
                    System.out.println("source\t" + source.getName() + "\t" + source.getProperty("greeting"));
                }
            }
        }
    }

    private static void delete(Path directory) throws IOException {
        try (var files = Files.list(directory)) {
            for (Path file : files.toList()) {
                Files.delete(file);
            }
        }
        Files.delete(directory);
    }
}
