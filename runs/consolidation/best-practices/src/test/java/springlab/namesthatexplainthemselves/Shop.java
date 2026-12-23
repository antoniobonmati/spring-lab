package springlab.namesthatexplainthemselves;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/** How the tests of this lesson start an application and call it. */
final class Shop {

    static ConfigurableApplicationContext start(Class<?>... sources) {
        return new SpringApplicationBuilder(sources)
                .run("--server.address=127.0.0.1", "--server.port=0");
    }

    static HttpResponse<String> get(ConfigurableApplicationContext app, String path)
            throws Exception {
        var url = URI.create("http://127.0.0.1:"
                + app.getEnvironment().getProperty("local.server.port") + path);
        try (var http = HttpClient.newHttpClient()) {
            return http.send(HttpRequest.newBuilder(url).build(),
                    HttpResponse.BodyHandlers.ofString());
        }
    }
}
