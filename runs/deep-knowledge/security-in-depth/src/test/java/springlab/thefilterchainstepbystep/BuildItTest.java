package springlab.thefilterchainstepbystep;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.thefilterchainstepbystep.buildit.AccountController;
import springlab.thefilterchainstepbystep.buildit.App;
import springlab.thefilterchainstepbystep.buildit.TwoChains;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void theApiAsksForAPasswordAndThePagesSendYouToSignIn() throws Exception {
        try (var app = new SpringApplicationBuilder(App.class, TwoChains.class, AccountController.class)
                        .run("--server.address=127.0.0.1", "--server.port=0");
                var http = HttpClient.newHttpClient()) {
            String base = "http://127.0.0.1:" + app.getEnvironment().getProperty("local.server.port");

            // The API asks for a password even from a browser.
            var api = get(http, base + "/api/orders", "text/html");
            assertThat(api.statusCode()).isEqualTo(401);
            assertThat(api.headers().firstValue("WWW-Authenticate")).hasValueSatisfying(
                    value -> assertThat(value).startsWith("Basic"));

            // The pages send even curl to the sign-in form.
            var page = get(http, base + "/account", "*/*");
            assertThat(page.statusCode()).isEqualTo(302);
            assertThat(page.headers().firstValue("Location")).hasValueSatisfying(
                    value -> assertThat(value).endsWith("/login"));
        }
    }

    private static HttpResponse<String> get(HttpClient http, String address, String accept) throws Exception {
        return http.send(
                HttpRequest.newBuilder(URI.create(address)).header("Accept", accept).build(),
                HttpResponse.BodyHandlers.ofString());
    }
}
