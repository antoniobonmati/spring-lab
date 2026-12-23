package springlab.findwhatisslowfirst;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationHandler;
import io.micrometer.observation.aop.ObservedAspect;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.micrometer.observation.autoconfigure.ObservationAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import springlab.testing.Database;

/** Proves what the lesson's "In depth" says. */
@ExtendWith(OutputCaptureExtension.class)
class InDepthTest {

    @RestController
    static class OneOrder {
        @GetMapping("/orders/{id}")
        String order(@PathVariable int id) {
            return "order " + id;
        }
    }

    @Test
    void observedDoesNothingUntilItIsEnabled() {
        List<String> names = new CopyOnWriteArrayList<>();
        ObservationHandler<Observation.Context> handler = new ObservationHandler<>() {
            @Override
            public void onStart(Observation.Context context) {
                names.add(context.getName());
            }

            @Override
            public boolean supportsContext(Observation.Context context) {
                return true;
            }
        };
        // The lesson's application without observed.properties.
        try (var app = new SpringApplicationBuilder(App.class)
                .sources(OrderController.class, LineOrders.class)
                .initializers(context -> context.getBeanFactory().registerSingleton("names", handler))
                .run(Database.empty()
                        .settings(
                                "--spring.sql.init.mode=always",
                                "--spring.sql.init.schema-locations=classpath:orders-schema.sql"))) {
            assertThat(FindWhatIsSlowFirstTest.get(app, "/orders").statusCode()).isEqualTo(200);

            assertThat(names).contains("http.server.requests").doesNotContain("orders.list");
        }
    }

    @Test
    void observedNeedsAspectJToo() {
        var runner = new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(ObservationAutoConfiguration.class))
                .withPropertyValues("management.observations.annotations.enabled=true");

        runner.run(context -> assertThat(context).hasSingleBean(ObservedAspect.class));
        // The same application without the jar that spring-boot-starter-aspectj brings.
        runner.withClassLoader(new FilteredClassLoader("org.aspectj"))
                .run(context -> assertThat(context).doesNotHaveBean(ObservedAspect.class));
    }

    @Test
    void theRequestTimerIsAlreadyThereAndNamedByThePattern() {
        try (var app = FindWhatIsSlowFirstTest.start(
                new SpringApplicationBuilder(App.class)
                        .sources(OrderController.class, LineOrders.class, OneOrder.class))) {
            FindWhatIsSlowFirstTest.get(app, "/orders/1");
            FindWhatIsSlowFirstTest.get(app, "/orders/2");
            var registry = app.getBean(MeterRegistry.class);
            long deadline = System.nanoTime() + 20_000_000_000L;
            // The timer is written just after the answer has left.
            while (registry.find("http.server.requests").timers().stream().mapToLong(t -> t.count()).sum() < 2) {
                assertThat(System.nanoTime()).isLessThan(deadline);
                Thread.onSpinWait();
            }

            assertThat(registry.get("http.server.requests").tag("uri", "/orders/{id}").timer().count())
                    .isEqualTo(2);
        }
    }

    @Test
    void theMetricsEndpointIsNotExposedUnlessYouSayIt() {
        try (var app = FindWhatIsSlowFirstTest.start(LineOrders.class)) {
            assertThat(FindWhatIsSlowFirstTest.get(app, "/actuator/metrics").statusCode())
                    .isEqualTo(404);
        }
        try (var app = FindWhatIsSlowFirstTest.start(
                LineOrders.class, "--management.endpoints.web.exposure.include=metrics")) {
            FindWhatIsSlowFirstTest.get(app, "/orders");
            long deadline = System.nanoTime() + 20_000_000_000L;
            while (FindWhatIsSlowFirstTest.get(app, "/actuator/metrics/http.server.requests").statusCode() != 200) {
                assertThat(System.nanoTime()).isLessThan(deadline);
                Thread.onSpinWait();
            }
        }
    }

    @Test
    void withOpenInViewOffTheLazyVersionFails() {
        try (var app = FindWhatIsSlowFirstTest.start(EntityOrders.class, "--spring.jpa.open-in-view=false")) {
            assertThat(FindWhatIsSlowFirstTest.get(app, "/orders").statusCode()).isEqualTo(500);
        }
    }

    @Test
    void hibernateCountsTheStatementsOfARequest(CapturedOutput output) {
        try (var app = FindWhatIsSlowFirstTest.start(
                EntityOrders.class,
                "--spring.jpa.properties.hibernate.generate_statistics=true",
                "--logging.level.org.hibernate.session.metrics=debug")) {
            FindWhatIsSlowFirstTest.get(app, "/orders");
        }
        assertThat(output.getOut()).contains("executing 6 JDBC statements");
    }
}
