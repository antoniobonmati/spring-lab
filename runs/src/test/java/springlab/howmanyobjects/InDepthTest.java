package springlab.howmanyobjects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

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
    void anObjectProviderGivesANewPrototypeEachTime() {
        try (var app = new AnnotationConfigApplicationContext()) {
            app.registerBean(AtomicInteger.class);
            app.register(PrototypeStore.class);
            app.refresh();
            ObjectProvider<CartStore> carts = app.getBeanProvider(CartStore.class);
            assertThat(carts.getObject()).isNotSameAs(carts.getObject());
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

    @Configuration
    static class RequestWithoutProxy {
        @Bean
        @Scope("request")
        CartStore cartStore() {
            return new CartStore(1);
        }
    }

    @Test
    void withoutAProxyTheApplicationDoesNotStart() {
        var app = new SpringApplicationBuilder(CartApp.class, RequestWithoutProxy.class);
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
