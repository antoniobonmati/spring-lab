package springlab;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/** Starts a lesson's application on a free port and asks it what a browser would. */
public final class Web {

    private Web() {}

    public static ConfigurableApplicationContext start(Class<?>... classes) {
        return new SpringApplicationBuilder(classes).run("--server.address=127.0.0.1", "--server.port=0");
    }

    /** The text of a GET that succeeded. */
    public static String get(ConfigurableApplicationContext app, String path) throws Exception {
        var address =
                URI.create("http://127.0.0.1:" + app.getEnvironment().getProperty("local.server.port") + path);
        try (var http = HttpClient.newHttpClient()) {
            var response = http.send(HttpRequest.newBuilder(address).build(), HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).isEqualTo(200);
            return response.body();
        }
    }
}
