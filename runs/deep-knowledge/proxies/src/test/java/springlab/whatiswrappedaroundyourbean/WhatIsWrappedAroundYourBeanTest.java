package springlab.whatiswrappedaroundyourbean;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.aop.framework.Advised;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.cache.interceptor.CacheInterceptor;
import org.springframework.jdbc.support.JdbcTransactionManager;
import springlab.Recording;

/** Asks for one price twice, with the cache and the transaction in each order, and records every step. */
class WhatIsWrappedAroundYourBeanTest {

    /** The class of the bean, what its proxy runs in order, and what was logged during each call. */
    record Run(String beanClass, List<String> chain, List<List<String>> calls, long connectionsTaken) {}

    @Test
    void recordsBothOrders() throws Exception {
        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("cache", run(CacheOutside.class));
        runs.put("transaction", run(TransactionOutside.class));

        for (Run run : runs.values()) {
            // One proxy of one generated class, however much is wrapped around the method.
            assertThat(run.beanClass()).isEqualTo("PriceService$$SpringCGLIB");
        }
        assertThat(runs.get("cache").chain()).containsExactly(
                "ExposeInvocationInterceptor", "AspectJAroundAdvice", "CacheInterceptor", "TransactionInterceptor");
        assertThat(runs.get("transaction").chain()).containsExactly(
                "ExposeInvocationInterceptor", "AspectJAroundAdvice", "TransactionInterceptor", "CacheInterceptor");
        assertThat(runs.get("cache").connectionsTaken()).isEqualTo(1);
        assertThat(runs.get("transaction").connectionsTaken()).isEqualTo(2);
        // The hit: the method does not run in either order.
        for (Run run : runs.values()) {
            assertThat(run.calls().get(0)).contains("your method runs");
            assertThat(run.calls().get(1)).doesNotContain("your method runs")
                    .contains("aspect: before", "Cache entry for key 'tea' found in cache(s) [prices]");
        }
        assertThat(runs.get("cache").calls().get(1)).noneMatch(line -> line.contains("transaction"));
        assertThat(runs.get("transaction").calls().get(1)).anyMatch(line -> line.startsWith("Creating new transaction"));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("app", Recording.source(App.class));
        recording.put("service", Recording.source(PriceService.class));
        recording.put("runner", Recording.source(PriceRunner.class));
        recording.put("aspect", Recording.source(LoggingAspect.class));
        recording.put("cache", Recording.source(CacheOutside.class));
        recording.put("transaction", Recording.source(TransactionOutside.class));
        Recording.save("what-is-wrapped-around-your-bean", recording);
    }

    private static Run run(Class<?> order) {
        try (var app = new SpringApplicationBuilder(App.class, PriceService.class, LoggingAspect.class, order).run()) {
            var prices = app.getBean(PriceService.class);
            var chain = Arrays.stream(((Advised) prices).getAdvisors())
                    .map(advisor -> advisor.getAdvice().getClass().getSimpleName())
                    .toList();
            var log = watch();
            List<List<String>> calls = new ArrayList<>();
            long connections = 0;
            for (int call = 0; call < 2; call++) {
                log.list.clear();
                assertThat(prices.price("tea")).isEqualTo("3 euros");
                connections += log.list.stream()
                        .filter(event -> event.getFormattedMessage().startsWith("Acquired Connection"))
                        .count();
                calls.add(read(log));
            }
            // CGLIB numbers its classes; the number depends on what else was generated before.
            String beanClass = prices.getClass().getSimpleName().replaceAll("\\$\\$\\d+$", "");
            return new Run(beanClass, chain, calls, connections);
        }
    }

    /** From now on, keeps what the lesson's classes, the cache and the transaction manager log. */
    private static ListAppender<ILoggingEvent> watch() {
        var appender = new ListAppender<ILoggingEvent>();
        appender.start();
        for (Class<?> type : List.of(
                PriceService.class, LoggingAspect.class, CacheInterceptor.class, JdbcTransactionManager.class)) {
            var logger = (Logger) LoggerFactory.getLogger(type);
            logger.setLevel(Level.TRACE);
            logger.addAppender(appender);
        }
        return appender;
    }

    /** The lines that say what happened; the others name connection objects, different in each run. */
    private static List<String> read(ListAppender<ILoggingEvent> log) {
        return log.list.stream()
                .map(ILoggingEvent::getFormattedMessage)
                .filter(line -> line.startsWith("aspect:") || line.equals("your method runs")
                        || line.startsWith("Creating new transaction") || line.startsWith("Initiating")
                        || line.startsWith("No cache entry") || line.startsWith("Cache entry"))
                .map(line -> line.replace(PriceService.class.getPackageName() + ".", ""))
                .toList();
    }
}
