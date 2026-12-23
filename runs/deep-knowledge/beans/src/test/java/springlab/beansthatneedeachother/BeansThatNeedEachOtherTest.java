package springlab.beansthatneedeachother;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.BeanCurrentlyInCreationException;
import org.springframework.beans.factory.config.InstantiationAwareBeanPostProcessor;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.NestedExceptionUtils;
import springlab.Recording;

/** Starts every wiring, with the setting off and on, creating each of the two beans first. */
class BeansThatNeedEachOtherTest {

    /** A bean that Spring started on, whose object now exists, or that is ready. */
    record Step(String bean, String event) {}

    record Start(List<Step> steps, boolean started, String error) {}

    record Run(Start orderFirst, Start invoiceFirst) {}

    record Code(String order, String invoice) {}

    @Test
    void recordsEveryStart() throws Exception {
        Map<String, Class<?>[]> wirings = new LinkedHashMap<>();
        wirings.put("constructors", new Class<?>[] {
            springlab.beansthatneedeachother.constructors.OrderService.class,
            springlab.beansthatneedeachother.constructors.InvoiceService.class
        });
        wirings.put("fields", new Class<?>[] {
            springlab.beansthatneedeachother.fields.OrderService.class,
            springlab.beansthatneedeachother.fields.InvoiceService.class
        });
        wirings.put("mixed", new Class<?>[] {
            springlab.beansthatneedeachother.mixed.OrderService.class,
            springlab.beansthatneedeachother.mixed.InvoiceService.class
        });

        Map<String, Run> runs = new LinkedHashMap<>();
        Map<String, Code> code = new LinkedHashMap<>();
        for (var wiring : wirings.entrySet()) {
            Class<?> order = wiring.getValue()[0];
            Class<?> invoice = wiring.getValue()[1];
            for (boolean allowed : new boolean[] {false, true}) {
                runs.put(wiring.getKey() + "-" + (allowed ? "allowed" : "default"),
                        new Run(start(allowed, order, invoice), start(allowed, invoice, order)));
            }
            code.put(wiring.getKey(), new Code(Recording.source(order), Recording.source(invoice)));
        }

        for (String never : List.of(
                "constructors-default", "constructors-allowed", "fields-default", "mixed-default")) {
            assertThat(runs.get(never).orderFirst().started()).as(never).isFalse();
            assertThat(runs.get(never).invoiceFirst().started()).as(never).isFalse();
        }
        assertThat(runs.get("fields-allowed").orderFirst().started()).isTrue();
        assertThat(runs.get("fields-allowed").invoiceFirst().started()).isTrue();

        // The same two classes: what differs is only which one Spring creates first.
        Run mixed = runs.get("mixed-allowed");
        assertThat(mixed.orderFirst().started()).isFalse();
        assertThat(mixed.orderFirst().steps()).containsExactly(
                new Step("OrderService", "started"),
                new Step("InvoiceService", "started"),
                new Step("InvoiceService", "exists"));
        assertThat(mixed.invoiceFirst().started()).isTrue();
        assertThat(mixed.invoiceFirst().steps()).containsExactly(
                new Step("InvoiceService", "started"),
                new Step("InvoiceService", "exists"),
                new Step("OrderService", "started"),
                new Step("OrderService", "exists"),
                new Step("OrderService", "ready"),
                new Step("InvoiceService", "ready"));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("code", code);
        recording.put("lazyOrder",
                Recording.source(springlab.beansthatneedeachother.lazy.OrderService.class));
        recording.put("lazyInvoice",
                Recording.source(springlab.beansthatneedeachother.lazy.InvoiceService.class));
        recording.put("orderController",
                Recording.source(springlab.beansthatneedeachother.lazy.OrderController.class));
        Recording.save("beans-that-need-each-other", recording);
    }

    /** Starts the two services; Spring creates them in the order they are listed. */
    private static Start start(boolean allowed, Class<?> first, Class<?> second) {
        List<Step> steps = new ArrayList<>();
        ApplicationContextInitializer<ConfigurableApplicationContext> watch = context ->
                context.getBeanFactory().addBeanPostProcessor(new InstantiationAwareBeanPostProcessor() {
                    @Override
                    public Object postProcessBeforeInstantiation(Class<?> type, String name) {
                        note(type, "started");
                        return null;
                    }

                    @Override
                    public boolean postProcessAfterInstantiation(Object bean, String name) {
                        note(bean.getClass(), "exists");
                        return true;
                    }

                    @Override
                    public Object postProcessAfterInitialization(Object bean, String name) {
                        note(bean.getClass(), "ready");
                        return bean;
                    }

                    private void note(Class<?> type, String event) {
                        if (type == first || type == second) {
                            steps.add(new Step(type.getSimpleName(), event));
                        }
                    }
                });
        var app = new SpringApplicationBuilder(App.class, first, second)
                .web(WebApplicationType.NONE)
                .initializers(watch);
        try (var context = app.run("--spring.main.allow-circular-references=" + allowed)) {
            return new Start(steps, true, null);
        } catch (RuntimeException failure) {
            Throwable cause = NestedExceptionUtils.getMostSpecificCause(failure);
            assertThat(cause).isInstanceOf(BeanCurrentlyInCreationException.class);
            return new Start(steps, false, cause.getMessage());
        }
    }
}
