package springlab.letthebrowserin;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.Recording;
import springlab.letthebrowserin.Caller.Result;
import springlab.security.Client;

/** Three callers ask three applications for the orders. Records who gets them. */
class LetTheBrowserInTest {

    static final String SHOP = "https://shop.example";
    static final String OTHER = "https://other.example";

    record Run(Result shop, Result other, Result script) {}

    @Test
    void recordsWhoGetsTheOrders() throws Exception {
        Run none = run(OrderController.class, SignInOnly.class);
        Run annotated = run(AnnotatedOrderController.class, SignInOnly.class);
        Run rules = run(OrderController.class, ShopMayCall.class);

        var script = new Result(null, 200, true);
        var unsigned = new Result(401, null, false);
        assertThat(none).isEqualTo(new Run(unsigned, unsigned, script));
        // The annotation is there, and the preflight is still refused: it has no password.
        assertThat(annotated).isEqualTo(new Run(unsigned, unsigned, script));
        assertThat(rules).isEqualTo(
                new Run(new Result(200, 200, true), new Result(403, null, false), script));

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("none", none);
        runs.put("annotated", annotated);
        runs.put("rules", rules);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("shop", SHOP);
        recording.put("other", OTHER);
        recording.put("runs", runs);
        recording.put("controller", Recording.source(OrderController.class));
        recording.put("annotatedController", Recording.source(AnnotatedOrderController.class));
        recording.put("signInOnly", Recording.source(SignInOnly.class));
        recording.put("shopMayCall", Recording.source(ShopMayCall.class));
        recording.put("bookRules",
                Recording.source(springlab.letthebrowserin.buildit.BookRules.class));
        Recording.save("let-the-browser-in", recording);
    }

    static ConfigurableApplicationContext start(String password, Class<?>... sources) {
        return new SpringApplicationBuilder(sources)
                .run("--server.address=127.0.0.1", "--server.port=0",
                        "--spring.security.user.password=" + password);
    }

    private static Run run(Class<?> controller, Class<?> rules) throws Exception {
        String password = UUID.randomUUID().toString();
        String signIn = Client.basic("user", password);
        try (var app = start(password, ShopApp.class, controller, rules)) {
            return new Run(
                    Caller.page(app, "/orders", SHOP, signIn),
                    Caller.page(app, "/orders", OTHER, signIn),
                    Caller.script(app, "/orders", signIn));
        }
    }
}
