package springlab.itrantwice;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import springlab.Recording;
import springlab.testing.Database;
import springlab.testing.JdbcWatch;

/** Two copies of one application fire the same scheduled job. How many reports go out? */
class ItRanTwiceTest {

    /** One thing one copy did. */
    record Step(String copy, String does) {}

    /** What the two copies did, in order, the copies whose report went out, and their thread. */
    record Run(List<Step> steps, List<String> reports, String thread) {}

    @Test
    void recordsTwoCopiesWithEachJobAndEachTiming() throws Exception {
        Map<String, Map<String, Run>> runs = new LinkedHashMap<>();
        Map<String, Class<?>> jobs = new LinkedHashMap<>();
        jobs.put("everyCopy", EveryCopy.class);
        jobs.put("lock", LockedWhileSending.class);
        jobs.put("claim", ClaimsTheRun.class);
        for (var job : jobs.entrySet()) {
            Map<String, Run> byTiming = new LinkedHashMap<>();
            byTiming.put("meanwhile", run(job.getValue(), true));
            byTiming.put("after", run(job.getValue(), false));
            runs.put(job.getKey(), byTiming);
        }

        assertThat(runs.get("everyCopy").get("meanwhile").reports()).containsExactly("A", "B");
        assertThat(runs.get("everyCopy").get("after").reports()).containsExactly("A", "B");
        // The lock is held only while the report is being sent: a moment later it is free again.
        assertThat(runs.get("lock").get("meanwhile").reports()).containsExactly("A");
        assertThat(runs.get("lock").get("after").reports()).containsExactly("A", "B");
        assertThat(runs.get("claim").get("meanwhile").reports()).containsExactly("A");
        assertThat(runs.get("claim").get("after").reports()).containsExactly("A");

        assertThat(runs.get("lock").get("meanwhile").steps())
                .extracting(step -> step.copy() + " " + step.does())
                .containsExactly(
                        "A fires", "A asks for the lock", "A sends", "B fires", "B asks for the lock",
                        "B commits", "B returns", "A commits", "A returns");
        assertThat(runs.get("claim").get("after").steps())
                .extracting(step -> step.copy() + " " + step.does())
                .containsExactly(
                        "A fires", "A claims today’s run", "A sends", "A returns", "B fires",
                        "B claims today’s run", "B returns");
        runs.values().forEach(byTiming -> byTiming.values()
                .forEach(run -> assertThat(run.thread()).isEqualTo("scheduling-1")));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("everyCopy", Recording.source(EveryCopy.class));
        recording.put("lock", Recording.source(LockedWhileSending.class));
        recording.put("claim", Recording.source(ClaimsTheRun.class));
        recording.put("schema", Files.readString(Path.of("src/main/resources/job-schema.sql")).strip());
        recording.put("app", Recording.source(springlab.itrantwice.buildit.App.class));
        recording.put("report", Recording.source(springlab.itrantwice.buildit.Report.class));
        Recording.save("it-ran-twice", recording);
    }

    private static Run run(Class<?> job, boolean meanwhile) {
        Database database = Database.empty();
        List<Step> steps = new CopyOnWriteArrayList<>();
        List<String> reports = new CopyOnWriteArrayList<>();
        var thread = new AtomicReference<String>();
        var second = new AtomicReference<Runnable>(() -> {});

        ReportMail mailOfA = () -> {
            thread.set(Thread.currentThread().getName());
            steps.add(new Step("A", "sends"));
            reports.add("A");
            second.get().run();
        };
        ReportMail mailOfB = () -> {
            steps.add(new Step("B", "sends"));
            reports.add("B");
        };
        try (var a = Copies.start(database, App.class, job, mailOfA, watch("A", steps));
                var b = Copies.start(database, App.class, job, mailOfB, watch("B", steps))) {
            Runnable fireB = () -> {
                steps.add(new Step("B", "fires"));
                Copies.fire(b).join();
                steps.add(new Step("B", "returns"));
            };
            if (meanwhile) second.set(fireB); // while A is still inside send()
            steps.add(new Step("A", "fires"));
            Copies.fire(a).join();
            steps.add(new Step("A", "returns"));
            if (!meanwhile) fireB.run();
        }
        return new Run(new ArrayList<>(steps), new ArrayList<>(reports), thread.get());
    }

    private static JdbcWatch watch(String copy, List<Step> steps) {
        return new JdbcWatch(call -> {
            if (call.sql().contains("pg_try_advisory_xact_lock")) steps.add(new Step(copy, "asks for the lock"));
            if (call.sql().startsWith("insert into job_run")) steps.add(new Step(copy, "claims today’s run"));
            if (call.kind().equals("commit")) steps.add(new Step(copy, "commits"));
        });
    }
}
