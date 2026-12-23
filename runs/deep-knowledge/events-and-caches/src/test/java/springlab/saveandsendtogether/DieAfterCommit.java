package springlab.saveandsendtogether;

import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.ApplicationListener;
import springlab.testing.JdbcWatch;

/**
 * Ends the JVM as soon as the database has committed: no shutdown, and nothing that Spring would
 * do after a commit gets to run.
 */
final class DieAfterCommit {

    static void install(SpringApplicationBuilder app) {
        var started = new AtomicBoolean();
        app.listeners((ApplicationListener<ApplicationStartedEvent>) event -> started.set(true))
                .initializers(context -> context.getBeanFactory().registerSingleton("die", new JdbcWatch(call -> {
                    if (call.kind().equals("commit") && started.get()) Runtime.getRuntime().halt(1);
                })));
    }
}
