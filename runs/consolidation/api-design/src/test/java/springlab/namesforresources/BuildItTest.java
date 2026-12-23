package springlab.namesforresources;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.namesforresources.buildit.BookApp;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void booksAreResources() throws Exception {
        try (var app = new SpringApplicationBuilder(BookApp.class).run(Shop.SETTINGS);
                var http = HttpClient.newHttpClient()) {
            var created = send(http, app, "POST", "/books", "{\"title\":\"Emma\"}");
            assertThat(created.statusCode()).isEqualTo(201);
            assertThat(created.headers().firstValue("Location")).contains("/books/2");
            assertThat(send(http, app, "GET", "/books/2", "").body()).contains("Emma");

            var refused = send(http, app, "PUT", "/books/1", "");
            assertThat(refused.statusCode()).isEqualTo(405);
            assertThat(refused.headers().firstValue("Allow").map(Shop::sorted))
                    .contains("DELETE, GET");

            assertThat(send(http, app, "DELETE", "/books/2", "").statusCode()).isEqualTo(204);
            assertThat(send(http, app, "GET", "/books/2", "").statusCode()).isEqualTo(404);
            assertThat(send(http, app, "GET", "/books", "").body()).doesNotContain("Emma");
        }
    }

    private static HttpResponse<String> send(
            HttpClient http,
            ConfigurableApplicationContext app,
            String method,
            String path,
            String json)
            throws Exception {
        return http.send(
                HttpRequest.newBuilder(Shop.address(app, path))
                        .header("Content-Type", "application/json")
                        .method(method, HttpRequest.BodyPublishers.ofString(json))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
    }
}
