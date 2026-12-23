package springlab.itrantwice;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.scheduling.annotation.ScheduledAnnotationBeanPostProcessor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import springlab.testing.Database;

/** Copies of the application, whose scheduled job runs when the test says, on its own thread. */
final class Copies {

    static ConfigurableApplicationContext start(Database database, Class<?> app, Object... beansAndSources) {
        var sources = new ArrayList<Class<?>>();
        var builder = new SpringApplicationBuilder(app);
        for (Object one : beansAndSources) {
            if (one instanceof Class<?> type) {
                sources.add(type);
            } else {
                builder.initializers(context -> context.getBeanFactory()
                        .registerSingleton(one.getClass().getSimpleName() + "Bean", one));
            }
        }
        return builder.sources(sources.toArray(Class<?>[]::new))
                .run(database.settings(
                        "--report.cron=0 0 0 29 2 *", // the clock stays out of it: the test fires
                        "--spring.sql.init.mode=always",
                        "--spring.sql.init.schema-locations=classpath:job-schema.sql"));
    }

    /** Runs the one scheduled method the application registered, on its scheduler's thread. */
    static CompletableFuture<Void> fire(ConfigurableApplicationContext app) {
        List<Runnable> tasks = app.getBean(ScheduledAnnotationBeanPostProcessor.class).getScheduledTasks().stream()
                .map(scheduled -> scheduled.getTask().getRunnable())
                .toList();
        if (tasks.size() != 1) throw new AssertionError("one scheduled method, not " + tasks.size());
        return CompletableFuture.runAsync(
                tasks.getFirst(), app.getBean(ThreadPoolTaskScheduler.class).getScheduledExecutor());
    }
}
