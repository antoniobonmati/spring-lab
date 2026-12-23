package springlab.bornuseddestroyed;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.SmartLifecycle;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import springlab.bornuseddestroyed.scanned.ScannedClient;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    static final List<String> CALLS = new ArrayList<>();

    public static class OnlyShutdown {
        public void shutdown() {
            CALLS.add("shutdown");
        }
    }

    public static class HiddenClose {
        void close() {
            CALLS.add("close");
        }
    }

    public static class Closeable implements AutoCloseable {
        @Override
        public void close() {
            CALLS.add("autoCloseable");
        }
    }

    /** Made before Spring starts, as if other code owned it. */
    static final OnlyShutdown SHARED = new OnlyShutdown();

    @Configuration
    static class Others {
        @Bean
        OnlyShutdown onlyShutdown() {
            return SHARED;
        }

        @Bean
        HiddenClose hiddenClose() {
            return new HiddenClose();
        }
    }

    @Test
    void aBeanMethodFindsShutdownWhenThereIsNoCloseAndOnlyPublicMethods() {
        CALLS.clear();
        new AnnotationConfigApplicationContext(Others.class).close();
        assertThat(CALLS).containsExactly("shutdown");
    }

    @Test
    void anImportedOrScannedClassIsClosedOnlyWhenItSaysSo() {
        CALLS.clear();
        new AnnotationConfigApplicationContext(Closeable.class).close();
        assertThat(CALLS).containsExactly("autoCloseable");

        var scanned = new AnnotationConfigApplicationContext("springlab.bornuseddestroyed.scanned");
        ScannedClient client = scanned.getBean(ScannedClient.class);
        scanned.close();
        assertThat(client.isClosed()).isFalse();
    }

    static class Executor extends AbstractExecutorService {
        @Override
        public void shutdown() {
            CALLS.add("shutdown");
        }

        @Override
        public boolean awaitTermination(long timeout, TimeUnit unit) {
            CALLS.add("awaitTermination");
            return true;
        }

        @Override
        public List<Runnable> shutdownNow() {
            return List.of();
        }

        @Override
        public boolean isShutdown() {
            return false;
        }

        @Override
        public boolean isTerminated() {
            return false;
        }

        @Override
        public void execute(Runnable task) {}
    }

    @Configuration
    static class WithExecutor {
        @Bean
        Executor executor() {
            return new Executor();
        }
    }

    @Test
    void anExecutorIsShutDownAndNotClosed() {
        CALLS.clear();
        new AnnotationConfigApplicationContext(WithExecutor.class).close();
        // close() would also have waited for the tasks to end.
        assertThat(CALLS).containsExactly("shutdown");
    }

    static class Worker implements SmartLifecycle {
        private boolean running;

        @Override
        public void start() {
            running = true;
        }

        @Override
        public void stop() {
            running = false;
            CALLS.add("stop");
        }

        @Override
        public boolean isRunning() {
            return running;
        }
    }

    static class Connection {
        public void close() {
            CALLS.add("connection closed");
        }
    }

    static class Repository {
        Repository(Connection connection) {}

        public void close() {
            CALLS.add("repository closed");
        }
    }

    @Configuration
    static class Dependents {
        // The repository is declared first, and still needs the connection.
        @Bean
        Repository repository(Connection connection) {
            return new Repository(connection);
        }

        @Bean
        Connection connection() {
            return new Connection();
        }

        @Bean
        Worker worker() {
            return new Worker();
        }
    }

    @Test
    void lifecycleBeansStopFirstAndDependentsAreDestroyedBeforeWhatTheyNeed() {
        CALLS.clear();
        new AnnotationConfigApplicationContext(Dependents.class).close();
        assertThat(CALLS).containsExactly("stop", "repository closed", "connection closed");
    }

    static class Printing {
        public void close() {
            System.out.println("closed on exit");
        }
    }

    @Configuration
    static class WithPrinting {
        @Bean
        Printing printing() {
            return new Printing();
        }
    }

    /** Runs an application and returns from main, without closing anything. */
    static class ExitWithoutClosing {
        public static void main(String[] args) {
            new SpringApplicationBuilder(WithPrinting.class).web(WebApplicationType.NONE).run(args);
        }
    }

    @Test
    void springBootClosesTheContextWhenTheJvmExitsUnlessToldNotTo() throws Exception {
        assertThat(outputOf()).contains("closed on exit");
        assertThat(outputOf("--spring.main.register-shutdown-hook=false")).doesNotContain("closed on exit");
    }

    private static String outputOf(String... args) throws Exception {
        List<String> command = new ArrayList<>(List.of(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", System.getProperty("java.class.path"),
                ExitWithoutClosing.class.getName()));
        command.addAll(List.of(args));
        Process java = new ProcessBuilder(command).redirectErrorStream(true).start();
        String output = new String(java.getInputStream().readAllBytes());
        assertThat(java.waitFor(30, TimeUnit.SECONDS)).isTrue();
        assertThat(java.exitValue()).isZero();
        return output;
    }
}
