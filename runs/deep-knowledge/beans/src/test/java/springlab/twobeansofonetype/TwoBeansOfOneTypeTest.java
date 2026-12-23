package springlab.twobeansofonetype;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.NoUniqueBeanDefinitionException;
import org.springframework.boot.SpringBootVersion;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.NestedExceptionUtils;
import springlab.Recording;

/** Starts every combination of the two declarations and the three constructors, and records it. */
class TwoBeansOfOneTypeTest {

    /** The gateway Checkout got, or why the application did not start. */
    record Run(String chosen, String error) {}

    @Test
    void recordsWhichBeanCheckoutGets() throws Exception {
        Map<String, Run> runs = new LinkedHashMap<>();
        Map<String, Class<?>> gateways = new LinkedHashMap<>();
        gateways.put("plain", Gateways.class);
        gateways.put("primary", GatewaysWithPrimary.class);
        Map<String, Class<? extends Checkout>> checkouts = new LinkedHashMap<>();
        checkouts.put("stripe", springlab.twobeansofonetype.stripe.NamedCheckout.class);
        checkouts.put("gateway", springlab.twobeansofonetype.gateway.PlainCheckout.class);
        checkouts.put("qualifier", springlab.twobeansofonetype.qualifier.QualifiedCheckout.class);

        for (var declared : gateways.entrySet()) {
            for (var checkout : checkouts.entrySet()) {
                runs.put(declared.getKey() + "-" + checkout.getKey(),
                        run(declared.getValue(), checkout.getValue()));
            }
        }

        assertThat(runs.get("plain-stripe").chosen()).isEqualTo("stripe");
        assertThat(runs.get("plain-gateway").chosen()).isNull();
        assertThat(runs.get("plain-gateway").error())
                .contains("expected single matching bean but found 2: stripe,paypal");
        assertThat(runs.get("plain-qualifier").chosen()).isEqualTo("stripe");
        // @Primary is stronger than the parameter's name.
        assertThat(runs.get("primary-stripe").chosen()).isEqualTo("paypal");
        assertThat(runs.get("primary-gateway").chosen()).isEqualTo("paypal");
        // A qualifier is stronger than @Primary.
        assertThat(runs.get("primary-qualifier").chosen()).isEqualTo("stripe");

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        Map<String, String> declarations = new LinkedHashMap<>();
        for (var declared : gateways.entrySet()) {
            declarations.put(declared.getKey(), Recording.source(declared.getValue()));
        }
        recording.put("gateways", declarations);
        Map<String, String> constructors = new LinkedHashMap<>();
        for (var checkout : checkouts.entrySet()) {
            constructors.put(checkout.getKey(), Recording.source(checkout.getValue()));
        }
        recording.put("checkouts", constructors);
        recording.put("greeters", Recording.source(Greeters.class));
        recording.put("greetController", Recording.source(GreetController.class));
        Recording.save("two-beans-of-one-type", recording);
    }

    private static Run run(Class<?> gateways, Class<? extends Checkout> checkout) {
        try (var app = new AnnotationConfigApplicationContext(gateways, checkout)) {
            return new Run(app.getBean(Checkout.class).gateway().name(), null);
        } catch (RuntimeException failure) {
            Throwable cause = NestedExceptionUtils.getMostSpecificCause(failure);
            assertThat(cause).isInstanceOf(NoUniqueBeanDefinitionException.class);
            return new Run(null, cause.getMessage());
        }
    }
}
