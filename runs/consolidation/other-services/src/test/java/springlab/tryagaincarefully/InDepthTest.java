package springlab.tryagaincarefully;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.resilience.annotation.EnableResilientMethods;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.web.client.HttpServerErrorException;
import springlab.otherservices.Shop;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    static class Bare {
        final AtomicInteger calls = new AtomicInteger();

        int calls() {
            return calls.get();
        }

        @Retryable(delay = 1)
        public void refused() {
            calls.incrementAndGet();
            throw new IllegalArgumentException("A bad request stays bad");
        }
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @Import(Bare.class)
    static class Ignored {}

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @EnableResilientMethods
    @Import(Bare.class)
    static class Enabled {}

    @Test
    void withoutEnableResilientMethodsNothingIsRetried() {
        assertThat(callsOf(Ignored.class)).isEqualTo(1);
    }

    @Test
    void byDefaultEveryExceptionIsRetriedThreeTimes() throws Exception {
        assertThat(callsOf(Enabled.class)).isEqualTo(4);
        assertThat(Retryable.class.getMethod("maxRetries").getDefaultValue()).isEqualTo(3L);
        assertThat(Retryable.class.getMethod("delay").getDefaultValue()).isEqualTo(1000L);
    }

    @Test
    void aMultiplierMakesEachWaitLonger() {
        var waits = RetryPolicy.builder().delay(Duration.ofMillis(100)).multiplier(2).build()
                .getBackOff().start();

        assertThat(List.of(waits.nextBackOff(), waits.nextBackOff(), waits.nextBackOff()))
                .containsExactly(100L, 200L, 400L);
    }

    @Test
    void whenTheTriesRunOutTheLastErrorIsThrownAndTheMoneyMayBeGone() {
        try (var bank = new Bank(99);
                var app = Shop.start(List.of(ShopApp.class, OrderKey.class),
                        "bank.url=" + bank.url())) {
            var failure = catchThrowable(() -> app.getBean(Payments.class).pay(7));

            assertThat(failure).isInstanceOf(HttpServerErrorException.class);
            assertThat(bank.attempts).hasSize(4);
            assertThat(bank.charges()).isEqualTo(1);
        }
    }

    private static int callsOf(Class<?> application) {
        try (var app = Shop.start(List.of(application))) {
            var bare = app.getBean(Bare.class);
            catchThrowable(bare::refused);
            return bare.calls();
        }
    }
}
