package springlab.howmanyobjects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @RestController
    static class FirstUse {
        private final CartStore cart;
        private final AtomicInteger created;

        FirstUse(CartStore cart, AtomicInteger created) {
            this.cart = cart;
            this.created = created;
        }

        @GetMapping("/first-use")
        List<Integer> createdBeforeAndAfterUsingTheStore() {
            int before = created.get();
            cart.count();
            return List.of(before, created.get());
        }
    }

    @Test
    void aRequestStoreIsCreatedWhenItsRequestFirstUsesIt() throws Exception {
        try (var app = new SpringApplicationBuilder(CartApp.class, RequestStore.class, FirstUse.class)
                        .run("--server.address=127.0.0.1", "--server.port=0");
                var http = HttpClient.newHttpClient()) {
            var get = HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                            + app.getEnvironment().getProperty("local.server.port") + "/first-use"))
                    .build();
            assertThat(http.send(get, HttpResponse.BodyHandlers.ofString()).body()).isEqualTo("[0,1]");
        }
    }

    @RestController
    static class Meeting {
        private final CyclicBarrier bothInside = new CyclicBarrier(2);

        @GetMapping("/thread")
        String thread() throws Exception {
            // Opens only when two requests are in here at the same time.
            bothInside.await(5, TimeUnit.SECONDS);
            return Thread.currentThread().getName();
        }
    }

    @Test
    void requestsAtTheSameTimeRunOneControllerOnDifferentThreads() throws Exception {
        try (var app = new SpringApplicationBuilder(CartApp.class, SingletonStore.class, Meeting.class)
                        .run("--server.address=127.0.0.1", "--server.port=0");
                var http = HttpClient.newHttpClient()) {
            var get = HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                            + app.getEnvironment().getProperty("local.server.port") + "/thread"))
                    .build();
            var first = http.sendAsync(get, HttpResponse.BodyHandlers.ofString());
            var second = http.sendAsync(get, HttpResponse.BodyHandlers.ofString());
            assertThat(first.get().statusCode()).isEqualTo(200);
            assertThat(second.get().statusCode()).isEqualTo(200);
            assertThat(first.get().body()).isNotEqualTo(second.get().body());
        }
    }

    static class Closeable implements AutoCloseable {
        final AtomicInteger closed;

        Closeable(AtomicInteger closed) {
            this.closed = closed;
        }

        @Override
        public void close() {
            closed.incrementAndGet();
        }
    }

    @Configuration
    static class TwoDefinitions {
        @Bean
        CartStore first() {
            return new CartStore(1);
        }

        @Bean
        CartStore second() {
            return new CartStore(2);
        }
    }

    @Test
    void aSingletonIsOnePerDefinitionAndContainer() {
        try (var one = new AnnotationConfigApplicationContext(TwoDefinitions.class);
                var other = new AnnotationConfigApplicationContext(TwoDefinitions.class)) {
            assertThat(one.getBeansOfType(CartStore.class)).hasSize(2);
            assertThat(one.getBean("first")).isSameAs(one.getBean("first"));
            assertThat(one.getBean("first")).isNotSameAs(other.getBean("first"));
        }
    }

    @Test
    void aPanelWithAnObjectProviderUsesANewPrototypeEachTime() {
        try (var app = new AnnotationConfigApplicationContext()) {
            app.registerBean(AtomicInteger.class);
            app.register(PrototypeStore.class, FreshCartPanel.class);
            app.refresh();
            FreshCartPanel panel = app.getBean(FreshCartPanel.class);
            assertThat(app.getBean(AtomicInteger.class)).hasValue(0);
            assertThat(panel.add("apple")).isEqualTo(1);
            assertThat(panel.add("apple")).isEqualTo(2);
        }
    }

    @Test
    void aRequestScopedBeanIsInjectedAsAProxy() {
        try (var app = new SpringApplicationBuilder(CartApp.class, RequestStore.class)
                .run("--server.port=0")) {
            CartStore injected = app.getBean(CartStore.class);
            assertThat(AopUtils.isCglibProxy(injected)).isTrue();
            assertThatThrownBy(injected::count).hasRootCauseInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Scope 'request' is not active");
        }
    }

    @Test
    void withoutAProxyTheApplicationDoesNotStart() {
        var app = new SpringApplicationBuilder(CartApp.class, RequestStoreWithoutProxy.class);
        assertThatThrownBy(() -> app.run("--server.port=0"))
                .hasStackTraceContaining("Scope 'request' is not active for the current thread");
    }

    @Configuration
    static class Closing {
        final AtomicInteger singletons = new AtomicInteger();
        final AtomicInteger prototypes = new AtomicInteger();

        @Bean
        Closeable single() {
            return new Closeable(singletons);
        }

        @Bean
        @Scope("prototype")
        Closeable each() {
            return new Closeable(prototypes);
        }
    }

    @Test
    void springDoesNotDestroyPrototypes() {
        var app = new AnnotationConfigApplicationContext(Closing.class);
        Closing config = app.getBean(Closing.class);
        app.getBean("each");
        app.close();
        assertThat(config.singletons).hasValue(1);
        assertThat(config.prototypes).hasValue(0);
    }
}
