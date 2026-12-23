package springlab.whatiswrappedaroundyourbean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.aop.PointcutAdvisor;
import org.springframework.aop.framework.Advised;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.BeanNotOfRequiredTypeException;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.Ordered;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.transaction.annotation.Transactional;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @EnableCaching
    static class Unordered {}

    @Test
    void withoutANumberCacheAndTransactionShareTheLowestPrecedence() {
        try (var app = start(App.class, PriceService.class, Unordered.class)) {
            var advisors = ((Advised) app.getBean(PriceService.class)).getAdvisors();
            assertThat(advisors).hasSize(2);
            assertThat(advisors).allSatisfy(advisor -> assertThat(((Ordered) advisor).getOrder())
                    .isEqualTo(Ordered.LOWEST_PRECEDENCE));
        }
    }

    @EnableAsync
    static class Background {}

    static class Mail {
        @Async
        @Transactional
        public void send() {}
    }

    @Test
    void asyncJoinsTheSameProxyAndGoesFirst() {
        try (var app = start(App.class, Mail.class, Background.class)) {
            var mail = app.getBean(Mail.class);
            var advisors = ((Advised) mail).getAdvisors();
            assertThat(advisors[0].getClass().getSimpleName()).isEqualTo("AsyncAnnotationAdvisor");
            assertThat(advisors).hasSize(2);
            assertThat(AopUtils.isAopProxy(mail)).isTrue();
        }
    }

    interface Stock {
        int left();
    }

    static class Shelf implements Stock {
        @Cacheable("stock")
        @Override
        public int left() {
            return 3;
        }
    }

    @Test
    void withoutClassProxiesTheBeanIsAJdkProxyAndNotYourClass() {
        try (var app = start(App.class, Shelf.class, Unordered.class)) {
            assertThat(AopUtils.isCglibProxy(app.getBean(Stock.class))).isTrue();
        }
        try (var app = new SpringApplicationBuilder(App.class, Shelf.class, Unordered.class)
                .run("--spring.aop.proxy-target-class=false")) {
            assertThat(AopUtils.isJdkDynamicProxy(app.getBean(Stock.class))).isTrue();
            assertThatThrownBy(() -> app.getBean("inDepthTest.Shelf", Shelf.class))
                    .isInstanceOf(BeanNotOfRequiredTypeException.class);
        }
    }

    @Test
    void aBeanThatNothingMatchesIsNotProxied() {
        try (var app = start(App.class, LoggingAspect.class, Shelf.class)) {
            assertThat(AopUtils.isAopProxy(app.getBean(Stock.class))).isFalse();
        }
    }

    private static ConfigurableApplicationContext start(Class<?>... classes) {
        return new SpringApplicationBuilder(classes).run();
    }
}
