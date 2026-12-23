package springlab.everyrequestpassesafilter;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import springlab.security.Client;

/** Proves what the lesson's "In depth" and "Why" say. */
@ExtendWith(OutputCaptureExtension.class)
class InDepthTest {

    @Test
    void thePasswordPrintedAtStartupSignsInTheUserNamedUser(CapturedOutput output)
            throws Exception {
        try (var app = Client.start(ShopApp.class, ProductController.class)) {
            var printed = Pattern.compile("Using generated security password: (\\S+)")
                    .matcher(output.getOut());
            assertThat(printed.find()).isTrue();
            String signIn = Client.basic("user", printed.group(1));

            assertThat(Client.send(app, "GET", "/products", "Authorization", signIn).statusCode())
                    .isEqualTo(200);
        }
    }

    @Test
    void theNextStartPrintsAnotherPassword(CapturedOutput output) {
        Client.start(ShopApp.class).close();
        Client.start(ShopApp.class).close();

        var printed = Pattern.compile("Using generated security password: (\\S+)")
                .matcher(output.getOut())
                .results()
                .map(match -> match.group(1))
                .toList();
        assertThat(printed).hasSize(2).doesNotHaveDuplicates();
    }

    @Test
    void aBrowserIsSentToASignInPage() throws Exception {
        try (var app = Client.start(ShopApp.class, ProductController.class)) {
            var response = Client.send(app, "GET", "/products", "Accept", "text/html");

            assertThat(response.statusCode()).isEqualTo(302);
            assertThat(response.headers().firstValue("Location"))
                    .hasValueSatisfying(to -> assertThat(to).endsWith("/login"));
        }
    }

    @Test
    void theErrorPageItselfStaysClosed() throws Exception {
        try (var app = Client.start(
                ShopApp.class, ProductController.class, OpenProductsAndErrors.class)) {
            assertThat(Client.send(app, "GET", "/error").statusCode()).isEqualTo(401);
        }
    }

    static class OpenEverything {
        @Bean
        SecurityFilterChain rules(HttpSecurity http) {
            return http.authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
                    .build();
        }
    }

    @Test
    void permitAllStillRefusesAWriteWithoutItsCsrfToken() throws Exception {
        try (var app = Client.start(ShopApp.class, ProductController.class, OpenEverything.class)) {
            assertThat(Client.send(app, "GET", "/products").statusCode()).isEqualTo(200);
            assertThat(Client.send(app, "POST", "/products").statusCode()).isEqualTo(403);
            assertThat(Client.send(app, "DELETE", "/products/1").statusCode()).isEqualTo(403);
        }
    }
}
