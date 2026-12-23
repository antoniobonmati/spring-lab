package springlab.bestpractices;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import javax.tools.ToolProvider;

/** The Java compiler, for code that a lesson says does not compile, or compiles differently. */
public final class Javac {

    /** Compiles one file against the test's classpath, and gives the compiler's complaints. */
    public static List<String> compile(Path source, Path into, String... options)
            throws IOException {
        var compiler = ToolProvider.getSystemJavaCompiler();
        var complaints = new DiagnosticCollector<JavaFileObject>();
        List<String> arguments = new ArrayList<>(List.of("-proc:none", "-d", into.toString(),
                "-classpath", System.getProperty("java.class.path")));
        arguments.addAll(List.of(options));
        try (var files = compiler.getStandardFileManager(complaints, Locale.ROOT, null)) {
            compiler.getTask(null, files, complaints, arguments, null,
                    files.getJavaFileObjects(source)).call();
        }
        return complaints.getDiagnostics().stream()
                .map(complaint -> complaint.getMessage(Locale.ROOT))
                .distinct()
                .toList();
    }
}
