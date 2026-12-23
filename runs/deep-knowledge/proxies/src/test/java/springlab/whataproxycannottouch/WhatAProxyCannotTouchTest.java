package springlab.whataproxycannottouch;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.aop.framework.Advised;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.util.ReflectionUtils;
import springlab.Recording;

/** Calls three methods on the bean and records which object ran each one, and what that object holds. */
class WhatAProxyCannotTouchTest {

    /** The two fields of one object, as they are. */
    record Fields(String currency, String rates) {}

    record Run(String answer, String error, String ranIn, boolean transaction) {}

    @Test
    void recordsWhichObjectRunsEachMethod() throws Exception {
        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        try (var app = new SpringApplicationBuilder(App.class, Rates.class, PriceList.class).run()) {
            var bean = app.getBean(PriceList.class);
            Object target = ((Advised) bean).getTargetSource().getTarget();

            Map<String, Run> runs = new LinkedHashMap<>();
            runs.put("currency", run(bean, PriceList::currency));
            runs.put("finalCurrency", run(bean, PriceList::finalCurrency));
            runs.put("finalPrice", run(bean, PriceList::finalPrice));

            assertThat(runs.get("currency")).isEqualTo(new Run("EUR", null, "PriceList", true));
            // A final method cannot be overridden, so it runs on the proxy, whose fields are empty.
            assertThat(runs.get("finalCurrency"))
                    .isEqualTo(new Run(null, null, "PriceList$$SpringCGLIB", false));
            assertThat(runs.get("finalPrice").ranIn()).isEqualTo("PriceList$$SpringCGLIB");
            assertThat(runs.get("finalPrice").error()).contains("because \"this.rates\" is null");
            assertThat(fields(bean)).isEqualTo(new Fields(null, null));
            assertThat(fields(target)).isEqualTo(new Fields("EUR", "Rates"));

            recording.put("proxy", fields(bean));
            recording.put("target", fields(target));
            recording.put("runs", runs);
        }
        recording.put("priceList", Recording.source(PriceList.class));
        recording.put("fixed", Recording.source(springlab.whataproxycannottouch.fixed.PriceList.class));
        recording.put("runner", Recording.source(springlab.whataproxycannottouch.fixed.CurrencyRunner.class));
        Recording.save("what-a-proxy-cannot-touch", recording);
    }

    private static Run run(PriceList bean, Function<PriceList, String> call) {
        var log = new ListAppender<ILoggingEvent>();
        log.start();
        for (Class<?> type : List.of(PriceList.class, JdbcTransactionManager.class)) {
            var logger = (Logger) LoggerFactory.getLogger(type);
            logger.setLevel(Level.DEBUG);
            logger.addAppender(log);
        }
        String answer = null;
        String error = null;
        try {
            answer = call.apply(bean);
        } catch (NullPointerException failure) {
            error = failure.getClass().getSimpleName() + ": "
                    + failure.getMessage().replace(PriceList.class.getPackageName() + ".", "");
        }
        var lines = log.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
        for (Class<?> type : List.of(PriceList.class, JdbcTransactionManager.class)) {
            ((Logger) LoggerFactory.getLogger(type)).detachAppender(log);
        }
        String ranIn = lines.stream()
                .filter(line -> line.startsWith("running in "))
                .map(line -> line.substring("running in ".length()).replaceAll("\\$\\$\\d+$", ""))
                .findFirst()
                .orElseThrow();
        return new Run(answer, error, ranIn,
                lines.stream().anyMatch(line -> line.startsWith("Creating new transaction")));
    }

    private static Fields fields(Object object) {
        Object currency = field(object, "currency");
        Object rates = field(object, "rates");
        return new Fields((String) currency, rates == null ? null : rates.getClass().getSimpleName());
    }

    private static Object field(Object object, String name) {
        var field = ReflectionUtils.findField(PriceList.class, name);
        ReflectionUtils.makeAccessible(field);
        return ReflectionUtils.getField(field, object);
    }
}
