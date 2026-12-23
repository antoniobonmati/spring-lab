package springlab.namesforresources;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.namesforresources.resources.OrderController;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @Test
    void optionsListsTheMethodsOfAnAddress() throws Exception {
        try (var app = start();
                var http = HttpClient.newHttpClient()) {
            var options = send(http, app, "OPTIONS", "/orders/7");

            assertThat(options.statusCode()).isEqualTo(200);
            assertThat(options.headers().firstValue("Allow")).hasValueSatisfying(
                    allow -> assertThat(allow.split(","))
                            .containsExactlyInAnyOrder("GET", "HEAD", "DELETE", "OPTIONS"));
        }
    }

    @Test
    void headIsAnsweredByTheGetMethodWithoutABody() throws Exception {
        try (var app = start();
                var http = HttpClient.newHttpClient()) {
            var head = send(http, app, "HEAD", "/orders/7");

            assertThat(head.statusCode()).isEqualTo(200);
            assertThat(head.body()).isEmpty();
        }
    }

    @Test
    void aSlashAtTheEndIsAnotherAddress() throws Exception {
        try (var app = start();
                var http = HttpClient.newHttpClient()) {
            assertThat(send(http, app, "GET", "/orders/7/").statusCode()).isEqualTo(404);
        }
    }

    private static HttpResponse<String> send(
            HttpClient http, ConfigurableApplicationContext app, String method, String path)
            throws Exception {
        return http.send(
                HttpRequest.newBuilder(Shop.address(app, path))
                        .method(method, HttpRequest.BodyPublishers.noBody())
                        .build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static ConfigurableApplicationContext start() {
        return new SpringApplicationBuilder(ShopApp.class, Orders.class, OrderController.class)
                .run(Shop.SETTINGS);
    }
}
