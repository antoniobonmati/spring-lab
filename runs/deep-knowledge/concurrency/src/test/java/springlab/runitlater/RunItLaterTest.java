package springlab.runitlater;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import springlab.Recording;
import springlab.testing.Database;

/** 100 calls of an @Async method at once, while the mail server takes its time. */
class RunItLaterTest {

    static final int CALLS = 100;

    /**
     * The application.properties of the run, the orders of each kind while nothing finishes, and the
     * threads that run them.
     */
    record Run(
            String properties,
            List<Integer> running,
            List<Integer> waiting,
            List<Integer> refused,
            List<String> threads,
            String caller) {}

    @Test
    void recordsOneHundredCallsWithThreeSettings() throws Exception {
        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("nothing", run());
        runs.put("maxSize", run("--spring.task.execution.pool.max-size=50"));
        runs.put("maxSizeAndQueue", run(
                "--spring.task.execution.pool.max-size=50", "--spring.task.execution.pool.queue-capacity=10"));

        // Eight threads, and a queue that never fills, so no ninth thread is ever made.
        for (String unbounded : List.of("nothing", "maxSize")) {
            assertThat(runs.get(unbounded).running()).isEqualTo(orders(1, 8));
            assertThat(runs.get(unbounded).waiting()).isEqualTo(orders(9, 100));
            assertThat(runs.get(unbounded).refused()).isEmpty();
        }
        // Ten wait, then the pool grows: order 19 runs while order 9 still waits.
        Run bounded = runs.get("maxSizeAndQueue");
        assertThat(bounded.running()).hasSize(50).startsWith(1, 2, 3, 4, 5, 6, 7, 8, 19);
        assertThat(bounded.waiting()).isEqualTo(orders(9, 18));
        assertThat(bounded.refused()).isEqualTo(orders(61, 100));
        runs.values().forEach(run -> {
            assertThat(run.threads()).hasSize(run.running().size()).allMatch(name -> name.startsWith("task-"));
            assertThat(run.caller()).isEqualTo("main");
        });

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("calls", CALLS);
        recording.put("runs", runs);
        recording.put("smallPool", String.join("\n", BuildItTest.SMALL_POOL));
        recording.put("mailer", Recording.source(Mailer.class));
        recording.put("app", Recording.source(App.class));
        recording.put("welcome", Recording.source(springlab.runitlater.buildit.Welcome.class));
        recording.put("signUps", Recording.source(springlab.runitlater.buildit.SignUps.class));
        Recording.save("run-it-later", recording);
    }

    private static List<Integer> orders(int from, int to) {
        return IntStream.rangeClosed(from, to).boxed().toList();
    }

    /** A mail server that keeps every delivery until told otherwise. */
    static final class Stuck implements MailServer {

        final Set<Integer> delivering = ConcurrentHashMap.newKeySet();
        final Set<String> threads = ConcurrentHashMap.newKeySet();
        final CountDownLatch gate = new CountDownLatch(1);

        @Override
        public void deliver(int order) {
            // A caller that waited here would wait for ever: fail instead.
            assertThat(Thread.currentThread().getName()).startsWith("task-");
            threads.add(Thread.currentThread().getName());
            delivering.add(order);
            try {
                gate.await();
            } catch (InterruptedException failure) {
                throw new IllegalStateException(failure);
            }
        }
    }

    private static Run run(String... settings) {
        var server = new Stuck();
        try (var app = new SpringApplicationBuilder(App.class)
                .sources(Mailer.class)
                .initializers(context -> context.getBeanFactory().registerSingleton("mailServer", server))
                .run(Database.empty().settings(settings))) {
            Mailer mailer = app.getBean(Mailer.class);
            var pool = app.getBean("applicationTaskExecutor", ThreadPoolTaskExecutor.class);
            List<Integer> refused = new ArrayList<>();
            for (int order = 1; order <= CALLS; order++) {
                try {
                    mailer.confirm(order);
                } catch (TaskRejectedException full) {
                    refused.add(order);
                }
            }
            // Every thread the pool made has its task; no sleeps needed.
            while (server.delivering.size() < pool.getPoolSize()) {
                Thread.onSpinWait();
            }
            List<Integer> running = server.delivering.stream().sorted().toList();
            List<Integer> waiting = orders(1, CALLS).stream()
                    .filter(order -> !running.contains(order) && !refused.contains(order))
                    .toList();
            assertThat(pool.getThreadPoolExecutor().getQueue()).hasSize(waiting.size());
            var threads = server.threads.stream().sorted((a, b) -> number(a) - number(b)).toList();
            server.gate.countDown();
            String properties = Stream.of(settings)
                    .map(setting -> setting.substring(2))
                    .collect(Collectors.joining("\n"));
            return new Run(
                    properties, running, waiting, refused, threads, Thread.currentThread().getName());
        }
    }

    private static int number(String thread) {
        return Integer.parseInt(thread.substring(thread.indexOf('-') + 1));
    }
}
