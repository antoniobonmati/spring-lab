package springlab;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/** Starts a lesson's application on a free port and sends it requests. */
public final class Web {

    private Web() {}

    public static ConfigurableApplicationContext start(Class<?>... classes) {
        return new SpringApplicationBuilder(classes).run("--server.address=127.0.0.1", "--server.port=0");
    }

    public static HttpResponse<String> send(ConfigurableApplicationContext app, String method, String path)
            throws Exception {
        return send(app, request(app, path).method(method, HttpRequest.BodyPublishers.noBody()));
    }

    /** A POST with a body, which says what kind of text the body is. */
    public static HttpResponse<String> post(
            ConfigurableApplicationContext app, String path, String contentType, String body) throws Exception {
        return send(
                app,
                request(app, path)
                        .header("Content-Type", contentType)
                        .POST(HttpRequest.BodyPublishers.ofString(body)));
    }

    private static HttpRequest.Builder request(ConfigurableApplicationContext app, String path) {
        String port = app.getEnvironment().getProperty("local.server.port");
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
    }

    private static HttpResponse<String> send(ConfigurableApplicationContext app, HttpRequest.Builder request)
            throws Exception {
        try (var http = HttpClient.newHttpClient()) {
            return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        }
    }
}
