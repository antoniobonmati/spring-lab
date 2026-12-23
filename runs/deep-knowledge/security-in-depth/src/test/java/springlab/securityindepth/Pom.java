package springlab.securityindepth;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

/** Reads the module's own pom, so the site never shows a dependency that was not used. */
public final class Pom {

    private Pom() {}

    public static String dependency(String artifact) throws IOException {
        var block = Pattern.compile("<dependency>\\s*<groupId>[^<]*</groupId>\\s*<artifactId>"
                        + artifact + "</artifactId>\\s*(<scope>test</scope>\\s*)?</dependency>")
                .matcher(Files.readString(Path.of("pom.xml")));
        if (!block.find()) throw new IllegalStateException("no dependency " + artifact);
        return block.group()
                .replaceAll("\\s*<scope>test</scope>", "")
                .replaceAll("(?m)^\\t\\t", "")
                .replace("\t", "    ");
    }
}
