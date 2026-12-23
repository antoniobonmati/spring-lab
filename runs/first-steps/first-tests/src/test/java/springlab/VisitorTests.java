package springlab;

import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;
import static org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder.request;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.core.LauncherFactory;

/** Runs a test class of a lesson with real JUnit and keeps what each method said. */
public final class VisitorTests {

    /** "failure" is JUnit's message, and empty when the test passed. */
    public record Result(String test, String failure) {}

    private VisitorTests() {}

    /** The results in the order the methods are written. */
    public static List<Result> run(Class<?> tests) throws IOException {
        List<Result> results = new ArrayList<>();
        var listener = new TestExecutionListener() {
            @Override
            public void executionFinished(TestIdentifier id, TestExecutionResult result) {
                if (id.isTest()) {
                    String failure = result.getThrowable().map(Throwable::getMessage).orElse("");
                    results.add(new Result(id.getDisplayName().replace("()", ""), failure.strip()));
                }
            }
        };
        LauncherFactory.create().execute(request().selectors(selectClass(tests)).build(), listener);
        String source = Recording.source(tests);
        results.sort(Comparator.comparingInt(result -> source.indexOf(" " + result.test() + "(")));
        return results;
    }
}
