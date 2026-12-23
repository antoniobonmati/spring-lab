package springlab.itrantwice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.annotation.ScheduledAnnotationBeanPostProcessor;
import org.springframework.scheduling.concurrent.SimpleAsyncTaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.transaction.annotation.Transactional;
import springlab.testing.Database;

/** Proves what the lesson's "In depth" says. */
@ExtendWith(OutputCaptureExtension.class)
class InDepthTest {

    static class Failing {

        final CountDownLatch three = new CountDownLatch(3);

        @Scheduled(fixedDelay = 1)
        void fails() {
            three.countDown();
            throw new IllegalStateException("again");
        }
    }

    static class TwoJobs {

        final CountDownLatch release = new CountDownLatch(1);
        final AtomicInteger started = new AtomicInteger();

        @Scheduled(cron = "0 0 0 29 2 *")
        void one() throws InterruptedException {
            started.incrementAndGet();
            release.await();
        }

        @Scheduled(cron = "0 0 0 29 2 *")
        void two() throws InterruptedException {
            one();
        }
    }

    /** Claims and sends in one transaction. */
    static class ClaimInTheSameTransaction {

        private final JdbcClient jdbc;
        private final ReportMail mail;

        ClaimInTheSameTransaction(JdbcClient jdbc, ReportMail mail) {
            this.jdbc = jdbc;
            this.mail = mail;
        }

        @Scheduled(cron = "0 0 0 29 2 *")
        @Transactional
        void sendReport() {
            int claimed = jdbc.sql("insert into job_run (job, day) values ('report', current_date) "
                            + "on conflict do nothing")
                    .update();
            if (claimed == 1) mail.send();
        }
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class WithoutEnableScheduling {}

    @Test
    void withoutEnableSchedulingNothingIsScheduled() {
        try (var app = new SpringApplicationBuilder(WithoutEnableScheduling.class, TwoJobs.class)
                .run(Database.empty().settings())) {
            assertThat(app.getBeanNamesForType(ScheduledAnnotationBeanPostProcessor.class))
                    .isEmpty();
        }
    }

    @Test
    void oneSchedulerThreadRunsOneJobAtATime() {
        try (var app = Copies.start(Database.empty(), App.class, TwoJobs.class)) {
            var scheduler = app.getBean(ThreadPoolTaskScheduler.class);
            var executor = scheduler.getScheduledThreadPoolExecutor();
            assertThat(executor.getCorePoolSize()).isEqualTo(1);
            var tasks = app.getBean(ScheduledAnnotationBeanPostProcessor.class).getScheduledTasks();
            var waiting = executor.getQueue().size(); // the two timers
            tasks.forEach(task -> scheduler.execute(task.getTask().getRunnable()));
            TwoJobs jobs = app.getBean(TwoJobs.class);
            while (jobs.started.get() < 1) {
                Thread.onSpinWait();
            }
            // One is running, on the only thread; the other is still in the queue.
            assertThat(executor.getQueue()).hasSize(waiting + 1);
            assertThat(jobs.started).hasValue(1);
            jobs.release.countDown();
            while (jobs.started.get() < 2) {
                Thread.onSpinWait();
            }
        }
    }

    @Test
    void withVirtualThreadsBootUsesAnotherScheduler() {
        try (var app = new SpringApplicationBuilder(App.class)
                .run(Database.empty().settings("--spring.threads.virtual.enabled=true"))) {
            assertThat(app.getBean("taskScheduler")).isInstanceOf(SimpleAsyncTaskScheduler.class);
        }
    }

    @Test
    void aJobThatThrowsIsLoggedAndRunsAgain(CapturedOutput output) throws InterruptedException {
        try (var app = Copies.start(Database.empty(), App.class, Failing.class)) {
            app.getBean(Failing.class).three.await();
        }
        assertThat(output.getOut()).contains("java.lang.IllegalStateException: again");
    }

    @Test
    void aClaimThatIsCommittedFirstIsNotGivenBackWhenTheSendingFails() {
        Database database = Database.empty();
        ReportMail broken = () -> {
            throw new IllegalStateException("mail server down");
        };
        var sent = new AtomicInteger();
        ReportMail working = sent::incrementAndGet;
        try (var a = Copies.start(database, App.class, ClaimsTheRun.class, broken);
                var b = Copies.start(database, App.class, ClaimsTheRun.class, working)) {
            assertThatThrownBy(() -> Copies.fire(a).join()).hasRootCauseMessage("mail server down");
            Copies.fire(b).join();
        }
        assertThat(sent).hasValue(0); // nobody sends today
    }

    @Test
    void aClaimInTheSameTransactionIsRolledBackAndAnotherCopyCanTakeIt() {
        Database database = Database.empty();
        ReportMail broken = () -> {
            throw new IllegalStateException("mail server down");
        };
        var sent = new AtomicInteger();
        ReportMail working = sent::incrementAndGet;
        try (var a = Copies.start(database, App.class, ClaimInTheSameTransaction.class, broken);
                var b = Copies.start(database, App.class, ClaimInTheSameTransaction.class, working)) {
            assertThatThrownBy(() -> Copies.fire(a).join()).hasRootCauseMessage("mail server down");
            Copies.fire(b).join();
        }
        assertThat(sent).hasValue(1);
    }
}
