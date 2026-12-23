package springlab.testing;

import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectMethod;
import static org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder.request;

import java.util.ArrayList;
import java.util.List;
import org.junit.platform.engine.DiscoverySelector;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.core.LauncherFactory;

/** Runs a test class of a lesson with real JUnit and keeps what each method said. */
public final class VisitorTests {

    /**
     * "failure" is empty when the test passed, and otherwise the message JUnit reports. When the
     * application did not start, that message is full of ids, so it is the last "Caused by".
     */
    public record Result(String test, String failure) {}

    private VisitorTests() {}

    /** The results in the order the tests ran. */
    public static List<Result> run(Class<?> tests) {
        return run(tests, selectClass(tests));
    }

    /** One method alone, as with {@code -Dtest=Name#method}. */
    public static Result run(Class<?> tests, String method) {
        return run(tests, selectMethod(tests, method)).getFirst();
    }

    private static List<Result> run(Class<?> tests, DiscoverySelector selector) {
        List<Result> results = new ArrayList<>();
        var listener = new TestExecutionListener() {
            @Override
            public void executionFinished(TestIdentifier id, TestExecutionResult result) {
                if (id.isTest()) {
                    String failure = result.getThrowable().map(VisitorTests::message).orElse("");
                    results.add(new Result(id.getDisplayName().replace("()", ""), failure));
                } else if (result.getThrowable().isPresent()) {
                    throw new AssertionError(id.getDisplayName(), result.getThrowable().get());
                }
            }
        };
        LauncherFactory.create().execute(request().selectors(selector).build(), listener);
        if (results.isEmpty()) {
            throw new AssertionError("No test ran in " + tests.getName());
        }
        return results;
    }

    private static String message(Throwable failure) {
        if (failure.getMessage().startsWith("Failed to load ApplicationContext")) {
            while (failure.getCause() != null) {
                failure = failure.getCause();
            }
        }
        return failure.getMessage().strip();
    }
}
