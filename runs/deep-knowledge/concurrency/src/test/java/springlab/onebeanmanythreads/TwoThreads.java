package springlab.onebeanmanythreads;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.util.AopTestUtils;
import org.springframework.transaction.TransactionExecution;
import org.springframework.transaction.TransactionExecutionListener;
import springlab.testing.Database;
import springlab.testing.JdbcWatch;

/**
 * Two threads, Ana's and Ben's, call one bean. Ana is held just before her commit until Ben has
 * either finished or is waiting for something, so the order is the same every time.
 */
final class TwoThreads implements TransactionExecutionListener {

    /**
     * One thing a thread did: whether it held the bean's lock then, and how many free seats the
     * database showed to anybody else right after.
     */
    record Step(String who, String does, boolean locked, int free) {}

    /** Every step in order, what Ana and Ben were told, and the tickets sold. */
    record Run(List<Step> steps, List<Boolean> told, int tickets) {}

    static ConfigurableApplicationContext start(Database database, String schema, Class<?>... classes) {
        return new SpringApplicationBuilder(App.class)
                .sources(classes)
                .run(database.settings(
                        "--spring.sql.init.mode=always", "--spring.sql.init.schema-locations=classpath:" + schema));
    }

    private final JdbcClient somebodyElse;
    private final List<Step> ana = new CopyOnWriteArrayList<>();
    private final List<Step> ben = new CopyOnWriteArrayList<>();
    private Object bean;
    private Runnable beforeAnaCommits = () -> {};

    private TwoThreads(Database database) {
        somebodyElse = database.sql();
    }

    static Run book(Class<? extends Seats> way) throws Exception {
        Database database = Database.empty();
        var threads = new TwoThreads(database);
        var app = new SpringApplicationBuilder(App.class)
                .sources(way)
                .initializers(context -> {
                    var beans = context.getBeanFactory();
                    beans.registerSingleton("watch", new JdbcWatch(threads::saw));
                    beans.registerSingleton("steps", threads);
                })
                .run(database.settings(
                        "--spring.sql.init.mode=always",
                        "--spring.sql.init.schema-locations=classpath:concert-schema.sql"));
        try (app; ExecutorService bens = Executors.newSingleThreadExecutor(task -> new Thread(task, "Ben"))) {
            Seats seats = app.getBean(Seats.class);
            threads.bean = AopTestUtils.getUltimateTargetObject(seats);
            threads.ana.clear(); // the schema was written with these connections too
            threads.ben.clear();

            var second = new ArrayList<CompletableFuture<Boolean>>();
            var meanwhile = new ArrayList<Step>();
            var bensThread = new AtomicReference<Thread>();
            threads.beforeAnaCommits = () -> {
                second.add(CompletableFuture.supplyAsync(
                        () -> {
                            bensThread.set(Thread.currentThread());
                            return seats.book("Ben");
                        },
                        bens));
                String waits = threads.waitsFor(second.getFirst(), bensThread);
                meanwhile.addAll(threads.ben);
                if (waits != null) meanwhile.add(new Step("Ben", waits, false, threads.free()));
            };

            var first = new ArrayList<Boolean>();
            var anas = new Thread(() -> first.add(seats.book("Ana")), "Ana");
            anas.start();
            anas.join();
            boolean benGot = second.getFirst().join();

            // Ana up to her commit, what Ben did meanwhile, Ana's commit, and the rest of Ben.
            var steps = new ArrayList<>(threads.ana.subList(0, threads.ana.size() - 1));
            steps.addAll(meanwhile);
            steps.add(threads.ana.getLast());
            int alreadyListed = (int) meanwhile.stream().filter(step -> !step.does().startsWith("waits")).count();
            steps.addAll(threads.ben.subList(alreadyListed, threads.ben.size()));
            return new Run(
                    steps,
                    List.of(first.getFirst(), benGot),
                    threads.somebodyElse.sql("select count(*) from ticket").query(Integer.class).single());
        }
    }

    /** What the other thread waits for, or null once it has finished. No sleeps: one must happen. */
    private String waitsFor(CompletableFuture<?> other, AtomicReference<Thread> thread) {
        while (!other.isDone()) {
            if (somebodyElse.sql("select count(*) from pg_locks where not granted")
                    .query(Integer.class)
                    .single() > 0) {
                return "waits for the row";
            }
            if (thread.get() != null && isBlockedOnBean(thread.get())) {
                return "waits for the lock";
            }
            Thread.onSpinWait();
        }
        other.join(); // fails here if it failed
        return null;
    }

    private boolean isBlockedOnBean(Thread thread) {
        var info = ManagementFactory.getThreadMXBean().getThreadInfo(thread.threadId());
        return info != null
                && info.getThreadState() == Thread.State.BLOCKED
                && info.getLockInfo().getIdentityHashCode() == System.identityHashCode(bean);
    }

    private int free() {
        return somebodyElse.sql("select free from concert where id = 1").query(Integer.class).single();
    }

    private void add(String does) {
        String who = Thread.currentThread().getName();
        if (!who.equals("Ana") && !who.equals("Ben")) return;
        (who.equals("Ana") ? ana : ben).add(new Step(who, does, Thread.holdsLock(bean), free()));
    }

    private void saw(JdbcWatch.Call call) {
        switch (call.kind()) {
            case "execute" -> add(switch (call.sql().substring(0, 6)) {
                case "select" -> "reads";
                case "update" -> "writes";
                default -> "sells";
            });
            case "commit" -> add("commits");
            default -> {}
        }
    }

    @Override
    public void afterBegin(TransactionExecution transaction, Throwable failure) {
        if (bean != null) add("begins");
    }

    @Override
    public void beforeCommit(TransactionExecution transaction) {
        if (Thread.currentThread().getName().equals("Ana")) beforeAnaCommits.run();
    }
}
