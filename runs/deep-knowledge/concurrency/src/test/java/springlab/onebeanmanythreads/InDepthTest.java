package springlab.onebeanmanythreads;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.util.AopTestUtils;
import org.springframework.transaction.TransactionExecution;
import org.springframework.transaction.TransactionExecutionListener;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import springlab.testing.Database;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @RestController
    static class Visits {

        static final CyclicBarrier BOTH_HAVE_READ = new CyclicBarrier(2);

        private int count;
        private final AtomicInteger atomic = new AtomicInteger();

        @GetMapping("/visit")
        String visit() throws InterruptedException, BrokenBarrierException {
            int seen = count; // a field: one for every thread. seen is each thread's own
            BOTH_HAVE_READ.await();
            count = seen + 1;
            atomic.incrementAndGet();
            return Thread.currentThread().getName() + " " + System.identityHashCode(this);
        }
    }

    @Test
    void twoRequestsHaveTheirOwnThreadAndShareTheObjectAndItsFields() throws Exception {
        try (var app = start(Database.empty(), Visits.class);
                var http = HttpClient.newHttpClient()) {
            var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                            + app.getEnvironment().getProperty("local.server.port") + "/visit"))
                    .build();
            var one = http.sendAsync(request, HttpResponse.BodyHandlers.ofString());
            var other = http.sendAsync(request, HttpResponse.BodyHandlers.ofString());
            String[] first = one.join().body().split(" ");
            String[] second = other.join().body().split(" ");

            assertThat(first[0]).isNotEqualTo(second[0]); // two threads
            assertThat(first[1]).isEqualTo(second[1]); // one object
            Visits visits = app.getBean(Visits.class);
            assertThat(visits.count).isEqualTo(1); // one visit is lost
            assertThat(visits.atomic).hasValue(2);
        }
    }

    static class Holder {

        Object proxy;

        @Transactional
        public synchronized boolean[] holds() {
            return new boolean[] {Thread.holdsLock(this), Thread.holdsLock(proxy)};
        }
    }

    @Test
    void synchronizedLocksTheObjectAndNotTheProxyAroundIt() {
        try (var app = start(Database.empty(), Holder.class)) {
            Holder proxy = app.getBean(Holder.class);
            Holder target = AopTestUtils.getUltimateTargetObject(proxy);
            assertThat(proxy).isNotSameAs(target);
            target.proxy = proxy;
            assertThat(proxy.holds()).containsExactly(true, false);
        }
    }

    static class Unbounded {

        private final JdbcClient jdbc;

        Unbounded(JdbcClient jdbc) {
            this.jdbc = jdbc;
        }

        /** No @Transactional: each statement is committed as it runs. */
        public synchronized boolean book() {
            int free = jdbc.sql("select free from concert where id = 1").query(Integer.class).single();
            if (free == 0) return false;
            jdbc.sql("update concert set free = ? where id = 1").param(free - 1).update();
            return true;
        }
    }

    @Test
    void withoutATransactionSynchronizedIsEnough() {
        try (var app = start(Database.empty(), Unbounded.class)) {
            Unbounded seats = app.getBean(Unbounded.class);
            var one = CompletableFuture.supplyAsync(seats::book);
            var other = CompletableFuture.supplyAsync(seats::book);
            assertThat(one.join() ^ other.join()).isTrue();
        }
    }

    @Test
    void aLockInOneCopyOfTheApplicationDoesNotStopAnother() {
        Database database = Database.empty();
        var somebodyElse = database.sql();
        try (var first = start(database, LockAroundSeats.class);
                var second = new SpringApplicationBuilder(App.class)
                        .sources(LockAroundSeats.class)
                        .run(database.settings())) {
            var other = new CompletableFuture<Boolean>();
            var once = new AtomicBoolean();
            var anas = first.getBean(TransactionTemplate.class);
            ((AbstractPlatformTransactionManager) anas.getTransactionManager())
                    .addListener(new TransactionExecutionListener() {
                        @Override
                        public void beforeCommit(TransactionExecution transaction) {
                            if (!once.compareAndSet(false, true)) return;
                            CompletableFuture.runAsync(() ->
                                    other.complete(second.getBean(Seats.class).book("Ben")));
                            // Ben is inside his own copy, waiting for the row, not for any Java lock.
                            while (somebodyElse.sql("select count(*) from pg_locks where not granted")
                                            .query(Integer.class)
                                            .single()
                                    == 0) {
                                Thread.onSpinWait();
                            }
                        }
                    });

            assertThat(first.getBean(Seats.class).book("Ana")).isTrue();
            assertThat(other.join()).isTrue();
        }
    }

    static class Repository {

        @PersistenceContext
        private EntityManager entities; // one field in one object

        Object[] injectedAndReal() {
            return new Object[] {entities, entities.getDelegate()};
        }
    }

    @Test
    void theInjectedEntityManagerIsADifferentSessionInEachTransaction() {
        try (var app = start(Database.empty(), Repository.class)) {
            Repository repository = app.getBean(Repository.class);
            var transaction = app.getBean(TransactionTemplate.class);
            var bothIn = new CyclicBarrier(2);
            Supplier<Object[]> session = () -> transaction.execute(status -> {
                await(bothIn);
                return repository.injectedAndReal();
            });
            var one = CompletableFuture.supplyAsync(session);
            var other = CompletableFuture.supplyAsync(session);
            assertThat(one.join()[0]).isSameAs(other.join()[0]); // the same object in the field
            assertThat(one.join()[1]).isNotSameAs(other.join()[1]); // a session for each transaction
        }
    }

    private static ConfigurableApplicationContext start(Database database, Class<?>... classes) {
        return new SpringApplicationBuilder(App.class)
                .sources(classes)
                .run(database.settings(
                        "--spring.sql.init.mode=always",
                        "--spring.sql.init.schema-locations=classpath:concert-schema.sql"));
    }

    private static void await(CyclicBarrier barrier) {
        try {
            barrier.await();
        } catch (InterruptedException | BrokenBarrierException failure) {
            throw new IllegalStateException(failure);
        }
    }
}
