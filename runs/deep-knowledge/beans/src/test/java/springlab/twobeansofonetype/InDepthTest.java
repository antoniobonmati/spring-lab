package springlab.twobeansofonetype;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.annotation.Priority;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Fallback;
import org.springframework.context.annotation.Primary;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    static class Everything {
        @Autowired
        List<PaymentGateway> list;

        @Autowired
        Map<String, PaymentGateway> byName;

        @Autowired
        PaymentGateway stripe;
    }

    @Test
    void aListAndAMapGetEveryCandidateAndAFieldFollowsTheSameRule() {
        try (var app = new AnnotationConfigApplicationContext(GatewaysWithPrimary.class, Everything.class)) {
            Everything everything = app.getBean(Everything.class);
            assertThat(everything.list).extracting(PaymentGateway::name).containsExactly("stripe", "paypal");
            assertThat(everything.byName).containsOnlyKeys("stripe", "paypal");
            assertThat(everything.stripe.name()).isEqualTo("paypal");
        }
    }

    @Configuration
    static class PayPalIsFallback {
        @Bean
        PaymentGateway stripe() {
            return new Gateway("stripe");
        }

        @Bean
        @Fallback
        PaymentGateway paypal() {
            return new Gateway("paypal");
        }
    }

    static class AsksForPayPal {
        final PaymentGateway gateway;

        AsksForPayPal(PaymentGateway paypal) {
            this.gateway = paypal;
        }
    }

    @Test
    void aFallbackBeanLosesEvenToTheParameterName() {
        try (var app = new AnnotationConfigApplicationContext(PayPalIsFallback.class, AsksForPayPal.class)) {
            assertThat(app.getBean(AsksForPayPal.class).gateway.name()).isEqualTo("stripe");
        }
    }

    @Priority(1)
    static class Preferred implements PaymentGateway {
        @Override
        public String name() {
            return "preferred";
        }
    }

    static class Ordinary implements PaymentGateway {
        @Override
        public String name() {
            return "ordinary";
        }
    }

    @Configuration
    static class WithPriority {
        @Bean
        Preferred preferred() {
            return new Preferred();
        }

        @Bean
        Ordinary ordinary() {
            return new Ordinary();
        }
    }

    static class AsksForOrdinary {
        final PaymentGateway gateway;

        AsksForOrdinary(PaymentGateway ordinary) {
            this.gateway = ordinary;
        }
    }

    static class AsksForNeither {
        final PaymentGateway gateway;

        AsksForNeither(PaymentGateway gateway) {
            this.gateway = gateway;
        }
    }

    @Test
    void theNameIsStrongerThanPriority() {
        try (var app = new AnnotationConfigApplicationContext(
                WithPriority.class, AsksForOrdinary.class, AsksForNeither.class)) {
            assertThat(app.getBean(AsksForOrdinary.class).gateway.name()).isEqualTo("ordinary");
            assertThat(app.getBean(AsksForNeither.class).gateway.name()).isEqualTo("preferred");
        }
    }

    @Configuration
    static class TwoPrimaries {
        @Bean
        @Primary
        PaymentGateway stripe() {
            return new Gateway("stripe");
        }

        @Bean
        @Primary
        PaymentGateway paypal() {
            return new Gateway("paypal");
        }
    }

    @Test
    void twoPrimaryBeansStopTheApplication() {
        assertThatThrownBy(() -> new AnnotationConfigApplicationContext(TwoPrimaries.class, AsksForNeither.class))
                .hasStackTraceContaining("more than one 'primary' bean found among candidates");
    }

    @Test
    void withoutTheParametersFlagTheNameIsNotThere(@TempDir Path directory) throws Exception {
        Path source = Files.writeString(directory.resolve("Unnamed.java"), """
                public class Unnamed {
                    public Unnamed(springlab.twobeansofonetype.PaymentGateway stripe) {}
                }
                """);
        // The same constructor as NamedCheckout, compiled by javac with no -parameters.
        int result = ToolProvider.getSystemJavaCompiler().run(null, null, null,
                "-d", directory.toString(), "-cp", "target/classes", source.toString());
        assertThat(result).isZero();

        try (var loader = new URLClassLoader(new URL[] {directory.toUri().toURL()})) {
            Class<?> unnamed = loader.loadClass("Unnamed");
            var app = new AnnotationConfigApplicationContext();
            app.setClassLoader(loader);
            app.register(Gateways.class, unnamed);
            assertThatThrownBy(app::refresh).hasStackTraceContaining("expected single matching bean but found 2");
        }
    }
}
