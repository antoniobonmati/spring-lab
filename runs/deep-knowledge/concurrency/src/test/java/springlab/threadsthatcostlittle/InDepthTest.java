package springlab.threadsthatcostlittle;

import static org.assertj.core.api.Assertions.assertThat;

import com.zaxxer.hikari.HikariDataSource;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.core.task.TaskExecutor;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.resilience.annotation.ConcurrencyLimit;
import org.springframework.resilience.annotation.EnableResilientMethods;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.util.AopTestUtils;
import org.springframework.transaction.support.TransactionTemplate;
import springlab.testing.Database;
import springlab.threadsthatcostlittle.ThreadsThatCostLittleTest.SlowService;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @Test
    void theDefaultPoolHasTenConnectionsAndAWaiterGivesUpAfterThirtySeconds() throws Exception {
        try (var service = new SlowService();
                var app = Running.start(Database.empty(), service.url())) {
            HikariDataSource pool = app.bean(HikariDataSource.class);
            assertThat(pool.getMaximumPoolSize()).isEqualTo(10);
            assertThat(pool.getConnectionTimeout()).isEqualTo(30_000);
        }
    }

    @Test
    void afterTheConnectionTimeoutTheWaiterFails() throws Exception {
        try (var service = new SlowService();
                var app = Running.start(
                        Database.empty(),
                        service.url(),
                        "--spring.datasource.hikari.maximum-pool-size=1",
                        "--spring.datasource.hikari.connection-timeout=250")) {
            var jdbc = app.bean(JdbcClient.class);
            app.bean(TransactionTemplate.class).executeWithoutResult(status -> {
                jdbc.sql("select 1").query(Integer.class).single(); // this transaction has the one connection
                var other = new ArrayList<Throwable>();
                var thread = Thread.ofVirtual().start(() -> {
                    try {
                        jdbc.sql("select 1").query(Integer.class).single();
                    } catch (RuntimeException failure) {
                        other.add(failure);
                    }
                });
                join(thread);
                assertThat(other).singleElement().isInstanceOf(CannotGetJdbcConnectionException.class);
            });
        }
    }

    @Test
    void withVirtualThreadsTomcatsThreadLimitDoesNothing() throws Exception {
        try (var service = new SlowService();
                var app = Running.start(
                        Database.empty(),
                        service.url(),
                        "--spring.threads.virtual.enabled=true",
                        "--server.tomcat.threads.max=1");
                var http = HttpClient.newHttpClient()) {
            var request = HttpRequest.newBuilder(app.uri("/price")).build();
            var one = http.sendAsync(request, HttpResponse.BodyHandlers.ofString());
            var other = http.sendAsync(request, HttpResponse.BodyHandlers.ofString());
            while (service.waiting() < 2) {
                Thread.onSpinWait();
            }
            service.answer();
            assertThat(one.join().body()).isEqualTo("42");
            assertThat(other.join().body()).isEqualTo("42");
        }
    }

    @Test
    void theApplicationsTaskExecutorStopsBeingAPool() {
        try (var virtual = start("--spring.threads.virtual.enabled=true");
                var platform = start()) {
            var executor = virtual.getBean("applicationTaskExecutor", TaskExecutor.class);
            assertThat(executor).isInstanceOf(SimpleAsyncTaskExecutor.class);
            var async = (SimpleAsyncTaskExecutor) executor;
            Thread one = CompletableFuture.supplyAsync(Thread::currentThread, async).join();
            Thread next = CompletableFuture.supplyAsync(Thread::currentThread, async).join();
            assertThat(one.isVirtual()).isTrue();
            assertThat(next).isNotSameAs(one); // a new one for each task
            assertThat(platform.getBean("applicationTaskExecutor", TaskExecutor.class))
                    .isInstanceOf(ThreadPoolTaskExecutor.class);
        }
    }

    static class Downstream {

        final AtomicInteger inside = new AtomicInteger();
        final CountDownLatch done = new CountDownLatch(1);

        @ConcurrencyLimit(2)
        public void call() throws InterruptedException {
            inside.incrementAndGet();
            done.await();
        }
    }

    @Configuration
    @EnableResilientMethods
    static class Limits {}

    @Test
    void aConcurrencyLimitMakesTheRestWait() {
        try (var app = new SpringApplicationBuilder(App.class)
                .sources(Limits.class, Downstream.class)
                .run(Database.empty().settings("--spring.threads.virtual.enabled=true"))) {
            Downstream downstream = app.getBean(Downstream.class);
            Downstream target = AopTestUtils.getUltimateTargetObject(downstream);
            List<Thread> five = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                five.add(Thread.ofVirtual().start(() -> {
                    try {
                        downstream.call();
                    } catch (InterruptedException failure) {
                        throw new IllegalStateException(failure);
                    }
                }));
            }
            // All five have stopped somewhere, and only two of them inside the method.
            while (five.stream().anyMatch(t -> t.getState() != Thread.State.WAITING) || target.inside.get() < 2) {
                Thread.onSpinWait();
            }
            assertThat(target.inside).hasValue(2);
            target.done.countDown();
            five.forEach(InDepthTest::join);
            assertThat(target.inside).hasValue(5);
        }
    }

    private static ConfigurableApplicationContext start(String... more) {
        return new SpringApplicationBuilder(App.class).run(Database.empty().settings(more));
    }

    private static void join(Thread thread) {
        try {
            thread.join();
        } catch (InterruptedException failure) {
            throw new IllegalStateException(failure);
        }
    }
}
