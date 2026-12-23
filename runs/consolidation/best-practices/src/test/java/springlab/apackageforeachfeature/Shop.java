package springlab.apackageforeachfeature;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.springframework.boot.builder.SpringApplicationBuilder;

/** Starts one of the applications of this lesson, asks it one thing and stops it. */
final class Shop {

    static String get(Class<?> application, String path) throws Exception {
        try (var app = new SpringApplicationBuilder(application)
                        .run("--server.address=127.0.0.1", "--server.port=0");
                var http = HttpClient.newHttpClient()) {
            var url = URI.create("http://127.0.0.1:"
                    + app.getEnvironment().getProperty("local.server.port") + path);
            return http.send(HttpRequest.newBuilder(url).build(),
                    HttpResponse.BodyHandlers.ofString()).body();
        }
    }
}
