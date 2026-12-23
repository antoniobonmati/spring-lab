package springlab.onebeanmanythreads;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import springlab.Recording;
import springlab.onebeanmanythreads.TwoThreads.Run;
import springlab.onebeanmanythreads.TwoThreads.Step;

/** One seat is left and two threads call one bean. How many are told they got it? */
class OneBeanManyThreadsTest {

    @Test
    void recordsTwoThreadsWithEachWayOfGuarding() throws Exception {
        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("synchronizedMethod", TwoThreads.book(SynchronizedSeats.class));
        runs.put("lockAround", TwoThreads.book(LockAroundSeats.class));
        runs.put("database", TwoThreads.book(GuardedSeats.class));

        // The lock is gone when the commit starts, so the second thread still reads one free seat.
        Run method = runs.get("synchronizedMethod");
        assertThat(method.told()).containsExactly(true, true);
        assertThat(method.tickets()).isEqualTo(2);
        assertThat(method.steps()).extracting(step -> step.who() + " " + step.does())
                .containsExactly(
                        "Ana begins", "Ana reads", "Ana writes", "Ana sells",
                        "Ben begins", "Ben reads", "Ben waits for the row",
                        "Ana commits", "Ben writes", "Ben sells", "Ben commits");
        assertThat(method.steps().get(5).free()).isEqualTo(1); // what Ben read
        assertThat(method.steps().get(7).locked()).isFalse(); // Ana's commit

        // The lock still holds during the commit, so the second thread reads none.
        Run around = runs.get("lockAround");
        assertThat(around.told()).containsExactly(true, false);
        assertThat(around.tickets()).isEqualTo(1);
        assertThat(around.steps()).extracting(step -> step.who() + " " + step.does() + " " + step.locked())
                .containsExactly(
                        "Ana begins true", "Ana reads true", "Ana writes true", "Ana sells true",
                        "Ben waits for the lock false",
                        "Ana commits true", "Ben begins true", "Ben reads true", "Ben commits true");

        // No lock in Java at all: the update itself asks for a free seat.
        Run database = runs.get("database");
        assertThat(database.told()).containsExactly(true, false);
        assertThat(database.tickets()).isEqualTo(1);
        assertThat(database.steps()).extracting(step -> step.who() + " " + step.does())
                .containsExactly(
                        "Ana begins", "Ana writes", "Ana sells",
                        "Ben begins", "Ben waits for the row",
                        "Ana commits", "Ben writes", "Ben commits");
        assertThat(database.steps()).allSatisfy(step -> assertThat(step.locked()).isFalse());

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("synchronizedMethod", Recording.source(SynchronizedSeats.class));
        recording.put("lockAround", Recording.source(LockAroundSeats.class));
        recording.put("database", Recording.source(GuardedSeats.class));
        recording.put("schema", Files.readString(Path.of("src/main/resources/concert-schema.sql")).strip());
        recording.put("couponSchema", Files.readString(Path.of("src/main/resources/coupon-schema.sql")).strip());
        recording.put("coupons", Recording.source(springlab.onebeanmanythreads.buildit.Coupons.class));
        recording.put("runner", Recording.source(springlab.onebeanmanythreads.buildit.CouponRunner.class));
        Recording.save("one-bean-many-threads", recording);
    }
}
