package springlab.readytorun.isithealthy;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.springframework.context.ConfigurableApplicationContext;

/** Requests to an application started here, on its web server or on its management one. */
final class Http {

    private static final HttpClient HTTP = HttpClient.newHttpClient();

    private Http() {}

    static HttpResponse<String> get(ConfigurableApplicationContext app, String path) {
        return send(app, "local.server.port", HttpRequest.newBuilder(), path);
    }

    static HttpResponse<String> send(ConfigurableApplicationContext app, String port,
            HttpRequest.Builder request, String path) {
        var url = URI.create("http://127.0.0.1:" + app.getEnvironment().getProperty(port) + path);
        try {
            return HTTP.send(request.uri(url).build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException failed) {
            throw new AssertionError(failed);
        } catch (InterruptedException interrupted) {
            throw new AssertionError(interrupted);
        }
    }
}
