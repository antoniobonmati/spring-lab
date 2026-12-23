package springlab.letthebrowserin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import springlab.security.Client;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    private static final String SHOP = LetTheBrowserInTest.SHOP;

    static class Open {
        @Bean
        SecurityFilterChain rules(HttpSecurity http) {
            http.authorizeHttpRequests(urls -> urls.anyRequest().permitAll());
            return http.build();
        }
    }

    /** The rules of the lesson, with the source under another name. */
    static class AnotherName {
        @Bean
        SecurityFilterChain rules(HttpSecurity http) {
            http.authorizeHttpRequests(urls -> urls.anyRequest().authenticated());
            http.cors(Customizer.withDefaults());
            return http.build();
        }

        @Bean
        CorsConfigurationSource shopSource() {
            var shop = new CorsConfiguration();
            shop.setAllowedOrigins(List.of(SHOP));
            var source = new UrlBasedCorsConfigurationSource();
            source.registerCorsConfiguration("/**", shop);
            return source;
        }
    }

    private final String password = UUID.randomUUID().toString();

    @Test
    void aSimpleRequestRunsEvenWhenThePageMayNotReadTheAnswer() throws Exception {
        try (var app = LetTheBrowserInTest.start(
                password, ShopApp.class, OrderController.class, Open.class)) {
            var response = Client.send(app, "GET", "/orders", "Origin", SHOP);

            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.body()).contains("Mug");
            assertThat(response.headers().firstValue("Access-Control-Allow-Origin")).isEmpty();
        }
    }

    @Test
    void withoutSpringSecurityTheAnnotationIsEnough() throws Exception {
        // The same application with Spring Boot's security switched off.
        String security = "org.springframework.boot.security.autoconfigure.";
        try (var app = new SpringApplicationBuilder(ShopApp.class, AnnotatedOrderController.class)
                .run("--server.address=127.0.0.1", "--server.port=0",
                        "--spring.autoconfigure.exclude=" + String.join(",",
                                security + "SecurityAutoConfiguration",
                                security + "UserDetailsServiceAutoConfiguration",
                                security + "web.servlet.SecurityFilterAutoConfiguration",
                                security + "web.servlet.ServletWebSecurityAutoConfiguration"))) {
            var preflight = Caller.preflight(app, "/orders", SHOP);

            assertThat(preflight.statusCode()).isEqualTo(200);
            assertThat(preflight.headers().firstValue("Access-Control-Allow-Origin"))
                    .contains(SHOP);
        }
    }

    @Test
    void anotherSchemeIsAnotherOrigin() throws Exception {
        try (var app = LetTheBrowserInTest.start(
                password, ShopApp.class, OrderController.class, ShopMayCall.class)) {
            var preflight = Caller.preflight(app, "/orders", "http://shop.example");

            assertThat(preflight.statusCode()).isEqualTo(403);
        }
    }

    @Test
    void theSourceIsFoundByItsName() throws Exception {
        try (var app = LetTheBrowserInTest.start(
                password, ShopApp.class, OrderController.class, AnotherName.class)) {
            var preflight = Caller.preflight(app, "/orders", SHOP);

            assertThat(preflight.headers().firstValue("Access-Control-Allow-Origin")).isEmpty();
        }
    }

    @Test
    void everyOriginTogetherWithCookiesIsRefused() {
        var configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("*"));
        configuration.setAllowCredentials(true);

        assertThatThrownBy(() -> configuration.checkOrigin(SHOP))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
