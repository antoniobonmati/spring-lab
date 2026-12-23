package springlab.otherservices;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/** How the tests of this topic start an application and call it. */
public final class Shop {

    /** An application made of these classes, with these properties, on a port of its own. */
    public static ConfigurableApplicationContext start(
            List<Class<?>> sources, String... properties) {
        List<String> settings =
                new ArrayList<>(List.of("--server.address=127.0.0.1", "--server.port=0"));
        for (String property : properties) {
            settings.add("--" + property);
        }
        return new SpringApplicationBuilder(sources.toArray(Class<?>[]::new))
                .run(settings.toArray(String[]::new));
    }

    public static String url(ConfigurableApplicationContext app) {
        return "http://127.0.0.1:" + app.getEnvironment().getProperty("local.server.port");
    }

    public static HttpResponse<String> get(ConfigurableApplicationContext app, String path) {
        return send(HttpRequest.newBuilder(URI.create(url(app) + path)).build());
    }

    public static HttpResponse<String> post(ConfigurableApplicationContext app, String path) {
        return send(HttpRequest.newBuilder(URI.create(url(app) + path))
                .POST(HttpRequest.BodyPublishers.noBody()).build());
    }

    private static HttpResponse<String> send(HttpRequest request) {
        try (var http = HttpClient.newHttpClient()) {
            return http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}
