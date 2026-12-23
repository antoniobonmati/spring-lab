package springlab.telltheothers;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.event.ApplicationListenerMethodAdapter;
import org.springframework.context.support.AbstractApplicationContext;
import org.springframework.context.support.GenericApplicationContext;
import springlab.Recording;
import springlab.testing.Database;

/** Publishes the same event while the beans are being made, and once they all are. */
class TellTheOthersTest {

    /**
     * One moment of a startup, in the order they happened. "listening" says whether PriceBoard's
     * method was a listener at that moment.
     */
    record Moment(String kind, String who, boolean listening) {}

    record Run(List<Moment> moments, List<String> heard, List<String> complaints) {}

    @Test
    void recordsAnEventPublishedFromPostConstructAndFromARunner() throws Exception {
        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("postConstruct", run(RatesLoader.class));
        runs.put("runner", run(RatesAtStartup.class));

        assertThat(runs.get("postConstruct").heard()).containsExactly("AuditLog");
        assertThat(runs.get("runner").heard()).containsExactlyInAnyOrder("AuditLog", "PriceBoard");
        // Nothing says that a listener missed it.
        runs.values().forEach(run -> assertThat(run.complaints()).isEmpty());
        assertThat(kinds(runs.get("postConstruct")))
                .containsExactly("published", "heard", "wired", "started");
        assertThat(kinds(runs.get("runner")))
                .containsExactly("wired", "started", "published", "heard", "heard");
        assertThat(runs.get("postConstruct").moments().getFirst().listening()).isFalse();
        assertThat(runs.get("postConstruct").moments().get(2).listening()).isTrue();

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("event", Recording.source(RatesLoaded.class));
        recording.put("postConstruct", Recording.source(RatesLoader.class));
        recording.put("runner", Recording.source(RatesAtStartup.class));
        recording.put("annotated", Recording.source(PriceBoard.class));
        recording.put("interface", Recording.source(AuditLog.class));
        Recording.save("tell-the-others", recording);
    }

    private static List<String> kinds(Run run) {
        return run.moments().stream().map(Moment::kind).toList();
    }

    static ConfigurableApplicationContext start(List<ILoggingEvent> logged, Class<?>... classes) {
        var said = new AppenderBase<ILoggingEvent>() {
            @Override
            protected void append(ILoggingEvent event) {
                logged.add(event);
            }
        };
        return new SpringApplicationBuilder(App.class)
                .sources(classes)
                .initializers(context -> {
                    said.start();
                    ((Logger) LoggerFactory.getLogger(App.class.getPackageName())).addAppender(said);
                })
                .run(Database.empty().settings());
    }

    private static Run run(Class<?> publisher) {
        List<Moment> moments = new ArrayList<>();
        List<String> heard = new ArrayList<>();
        List<String> complaints = new ArrayList<>();
        var starting = new GenericApplicationContext[1];
        var appender = new AppenderBase<ILoggingEvent>() {
            @Override
            protected void append(ILoggingEvent event) {
                String logger = event.getLoggerName();
                String who = logger.substring(logger.lastIndexOf('.') + 1);
                if (event.getLevel().isGreaterOrEqual(Level.WARN)) {
                    complaints.add(event.getFormattedMessage());
                } else if (logger.startsWith(App.class.getPackageName())) {
                    boolean published = event.getFormattedMessage().contains("publishes");
                    moments.add(new Moment(published ? "published" : "heard", who, listening(starting[0])));
                    if (!published) heard.add(who);
                }
            }
        };
        var root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        try (var app = new SpringApplicationBuilder(App.class)
                .sources(AuditLog.class, PriceBoard.class, publisher)
                .initializers(context -> {
                    starting[0] = (GenericApplicationContext) context;
                    appender.start();
                    root.addAppender(appender);
                    // Called once every singleton is made, after Spring's own such callbacks.
                    starting[0].registerBean("watch", SmartInitializingSingleton.class, () -> () ->
                            moments.add(new Moment("wired", "", listening(starting[0]))));
                })
                .listeners((ApplicationListener<ApplicationStartedEvent>)
                        started -> moments.add(new Moment("started", "", listening(starting[0]))))
                .run(Database.empty().settings())) {
            return new Run(moments, heard, complaints);
        } finally {
            root.detachAppender(appender);
        }
    }

    static boolean listening(AbstractApplicationContext context) {
        return context.getApplicationListeners().stream()
                .anyMatch(listener -> listener instanceof ApplicationListenerMethodAdapter method
                        && method.getListenerId().startsWith(PriceBoard.class.getName()));
    }
}
