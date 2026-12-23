package springlab.beansthatneedeachother;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Lazy;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @Test
    void plainSpringAllowsTheCycleThatSpringBootRefuses() {
        try (var app = new AnnotationConfigApplicationContext(
                springlab.beansthatneedeachother.fields.OrderService.class,
                springlab.beansthatneedeachother.fields.InvoiceService.class)) {
            assertThat(app.getBeanDefinitionNames()).contains("orderService", "invoiceService");
        }
    }

    static class Lazily {
        final Other other;

        Lazily(@Lazy Other other) {
            this.other = other;
        }

        void ping() {}
    }

    static class Other {
        Other(Lazily lazily) {
            lazily.ping();
        }

        String name() {
            return "other";
        }
    }

    @Test
    void lazyInjectsAProxyThatFindsTheBeanWhenFirstUsed() {
        try (var app = new AnnotationConfigApplicationContext(Lazily.class, Other.class)) {
            Other injected = app.getBean(Lazily.class).other;
            assertThat(AopUtils.isCglibProxy(injected)).isTrue();
            assertThat(injected).isNotSameAs(app.getBean(Other.class));
            assertThat(injected.name()).isEqualTo("other");
        }
    }

    static class Eager {
        Eager(@Lazy Back back) {
            back.name();
        }
    }

    static class Back {
        Back(Eager eager) {}

        String name() {
            return "back";
        }
    }

    @Test
    void usingTheLazyProxyInTheConstructorBringsTheCycleBack() {
        assertThatThrownBy(() -> new AnnotationConfigApplicationContext(Eager.class, Back.class))
                .hasStackTraceContaining("Requested bean is currently in creation");
    }

    static class Asking {
        final ObjectProvider<Asked> asked;

        Asking(ObjectProvider<Asked> asked) {
            this.asked = asked;
        }
    }

    static class Asked {
        Asked(Asking asking) {}
    }

    @Test
    void anObjectProviderBreaksTheCycleWithoutAProxy() {
        var app = new AnnotationConfigApplicationContext();
        app.setAllowCircularReferences(false);
        app.register(Asking.class, Asked.class);
        app.refresh();
        try (app) {
            assertThat(app.getBean(Asking.class).asked.getObject()).isSameAs(app.getBean(Asked.class));
        }
    }
}
