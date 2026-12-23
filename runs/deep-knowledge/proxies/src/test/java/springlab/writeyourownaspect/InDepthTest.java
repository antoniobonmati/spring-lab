package springlab.writeyourownaspect;

import static org.assertj.core.api.Assertions.assertThat;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import springlab.writeyourownaspect.unregistered.Unregistered;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @Logged
    static class Marked {
        public void place() {}
    }

    static class Child extends Marked {
        public void cancel() {}
    }

    @Test
    void withinSeesOnlyTheMethodsDeclaredInTheMarkedClass() {
        var run = WriteYourOwnAspectTest.run(WithinAspect.class, Child.class, Child.class, child -> {
            child.place();
            child.cancel();
        });
        assertThat(run.logged()).containsExactly("logged place()");
    }

    interface Stock {
        @Transactional(readOnly = true)
        boolean inTransaction();
    }

    static class Shelf implements Stock {
        @Override
        public boolean inTransaction() {
            return TransactionSynchronizationManager.isActualTransactionActive();
        }
    }

    @Test
    void transactionalOnAnInterfaceMethodStillWorks() {
        try (var app = start(Shelf.class)) {
            assertThat(app.getBean(Stock.class).inTransaction()).isTrue();
        }
    }

    static class Prices {
        public String price() {
            return "3 euros";
        }
    }

    @Aspect
    static class Forgetful {
        @Around("execution(* *..InDepthTest.Prices.price())")
        void around(ProceedingJoinPoint call) throws Throwable {
            call.proceed();
        }
    }

    @Test
    void anAroundAdviceThatReturnsNothingSwallowsTheResult() {
        try (var app = start(Prices.class, Forgetful.class)) {
            assertThat(app.getBean(Prices.class).price()).isNull();
        }
    }

    @Test
    void anAspectThatScanningFindsNoBeanForDoesNothing() {
        try (var app = new AnnotationConfigApplicationContext()) {
            app.register(App.class);
            app.scan("springlab.writeyourownaspect.unregistered");
            app.refresh();
            assertThat(app.getBeanNamesForType(Unregistered.Silent.class)).isEmpty();
            assertThat(AopUtils.isAopProxy(app.getBean(Unregistered.Service.class))).isFalse();
        }
    }

    private static ConfigurableApplicationContext start(Class<?>... classes) {
        return new SpringApplicationBuilder(App.class).sources(classes).run();
    }
}
