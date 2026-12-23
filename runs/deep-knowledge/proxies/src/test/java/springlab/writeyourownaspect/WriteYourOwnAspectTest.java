package springlab.writeyourownaspect;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.aop.support.AopUtils;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.Recording;

/** Runs two pointcuts against one annotation written in three places. */
class WriteYourOwnAspectTest {

    /** Whether Spring made a proxy at all, and what the aspect logged while place() and cancel() ran. */
    record Run(boolean proxied, List<String> logged) {}

    @Test
    void recordsWhatEachPointcutCatches() throws Exception {
        Map<String, Run> runs = new LinkedHashMap<>();
        for (var aspect : Map.of("annotation", AnnotationAspect.class, "within", WithinAspect.class)
                .entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()) {
            runs.put(aspect.getKey() + "-method", run(aspect.getValue(),
                    springlab.writeyourownaspect.onmethod.OrderService.class,
                    springlab.writeyourownaspect.onmethod.OrderService.class,
                    service -> {
                        service.place();
                        service.cancel();
                    }));
            runs.put(aspect.getKey() + "-class", run(aspect.getValue(),
                    springlab.writeyourownaspect.onclass.OrderService.class,
                    springlab.writeyourownaspect.onclass.OrderService.class,
                    service -> {
                        service.place();
                        service.cancel();
                    }));
            runs.put(aspect.getKey() + "-interface", run(aspect.getValue(),
                    springlab.writeyourownaspect.oninterface.OrderService.class,
                    springlab.writeyourownaspect.oninterface.Orders.class,
                    service -> {
                        service.place();
                        service.cancel();
                    }));
        }

        assertThat(runs.get("annotation-method")).isEqualTo(new Run(true, List.of("logged place()")));
        assertThat(runs.get("annotation-class")).isEqualTo(new Run(false, List.of()));
        assertThat(runs.get("annotation-interface")).isEqualTo(new Run(false, List.of()));
        assertThat(runs.get("within-method")).isEqualTo(new Run(false, List.of()));
        assertThat(runs.get("within-class")).isEqualTo(new Run(true, List.of("logged place()", "logged cancel()")));
        assertThat(runs.get("within-interface")).isEqualTo(new Run(false, List.of()));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("annotation", Recording.source(AnnotationAspect.class));
        recording.put("within", Recording.source(WithinAspect.class));
        recording.put("method", Recording.source(springlab.writeyourownaspect.onmethod.OrderService.class));
        recording.put("class", Recording.source(springlab.writeyourownaspect.onclass.OrderService.class));
        recording.put("interface", Recording.source(springlab.writeyourownaspect.oninterface.Orders.class)
                + "\n\n" + Recording.source(springlab.writeyourownaspect.oninterface.OrderService.class));
        recording.put("logged", Recording.source(Logged.class));
        recording.put("both", Recording.source(LoggedAspect.class));
        Recording.save("write-your-own-aspect", recording);
    }

    static <T> Run run(Class<?> aspect, Class<?> service, Class<T> injected, Consumer<T> calls) {
        try (var app = new SpringApplicationBuilder(App.class, aspect, service).run()) {
            var log = watch();
            T bean = app.getBean(injected);
            calls.accept(bean);
            return new Run(AopUtils.isAopProxy(bean), read(log));
        }
    }

    static ListAppender<ILoggingEvent> watch() {
        var appender = new ListAppender<ILoggingEvent>();
        appender.start();
        ((Logger) LoggerFactory.getLogger("aspect")).addAppender(appender);
        return appender;
    }

    static List<String> read(ListAppender<ILoggingEvent> appender) {
        ((Logger) LoggerFactory.getLogger("aspect")).detachAppender(appender);
        return appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
    }
}
