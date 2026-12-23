package springlab.runitlater;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import springlab.testing.Database;

/** Proves what the lesson's "In depth" says. */
@ExtendWith(OutputCaptureExtension.class)
class InDepthTest {

    static class Tasks {

        @Async
        public CompletableFuture<String> thread() {
            return CompletableFuture.completedFuture(Thread.currentThread().getName());
        }

        public CompletableFuture<String> threadFromInside() {
            return thread();
        }

        @Async
        public void failQuietly() {
            throw new IllegalStateException("nobody waits for this");
        }

        @Async
        public CompletableFuture<Void> failLoudly() {
            throw new IllegalStateException("somebody does");
        }

        @Async
        public CompletableFuture<Boolean> inTransaction() {
            return CompletableFuture.completedFuture(TransactionSynchronizationManager.isActualTransactionActive());
        }
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class WithoutEnableAsync {}

    @Test
    void withoutEnableAsyncTheCallerDoesTheWorkAndNothingSaysSo() {
        try (var app = new SpringApplicationBuilder(WithoutEnableAsync.class, Tasks.class)
                .run(Database.empty().settings())) {
            assertThat(app.getBean(Tasks.class).thread().join())
                    .isEqualTo(Thread.currentThread().getName());
        }
    }

    @Test
    void aCallFromTheSameClassStaysOnTheCallersThread() {
        try (var app = start()) {
            Tasks tasks = app.getBean(Tasks.class);
            assertThat(tasks.thread().join()).startsWith("task-");
            assertThat(tasks.threadFromInside().join())
                    .isEqualTo(Thread.currentThread().getName());
        }
    }

    @Test
    void anExceptionReachesTheCallerOnlyThroughAFuture(CapturedOutput output) {
        try (var app = start()) {
            Tasks tasks = app.getBean(Tasks.class);
            tasks.failQuietly(); // returns normally
            while (!output.getOut().contains("nobody waits for this")) {
                Thread.onSpinWait();
            }
            assertThat(output.getOut()).contains("SimpleAsyncUncaughtExceptionHandler");
            assertThatThrownBy(() -> tasks.failLoudly().join()).hasRootCauseMessage("somebody does");
        }
    }

    @Test
    void theCallersTransactionDoesNotFollowToTheOtherThread() {
        try (var app = start()) {
            app.getBean(TransactionTemplate.class).executeWithoutResult(status -> {
                assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isTrue();
                assertThat(app.getBean(Tasks.class).inTransaction().join()).isFalse();
            });
        }
    }

    private static ConfigurableApplicationContext start() {
        return new SpringApplicationBuilder(App.class, Tasks.class).run(Database.empty().settings());
    }
}
