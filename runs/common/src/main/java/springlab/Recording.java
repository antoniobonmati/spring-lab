package springlab;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/** Saves what a lesson's run really did where the site reads it. Call it from a topic's module. */
public final class Recording {

    private static final JsonMapper JSON =
            JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();

    private Recording() {}

    public static void save(String lessonSlug, Object recording) throws IOException {
        Path file = Path.of("../../../site/src/app/lessons", lessonSlug, "recording.json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, JSON.writeValueAsString(recording) + "\n");
    }

    /** The source of a class that was run, without its package and imports. */
    public static String source(Class<?> type) throws IOException {
        Path file = Path.of("src/main/java", type.getName().replace('.', '/') + ".java");
        return Files.readAllLines(file).stream()
                .filter(line -> !line.startsWith("package ") && !line.startsWith("import "))
                .collect(Collectors.joining("\n"))
                .strip();
    }
}
