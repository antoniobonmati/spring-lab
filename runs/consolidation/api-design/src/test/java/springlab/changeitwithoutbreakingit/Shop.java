package springlab.changeitwithoutbreakingit;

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

    /** The lines of application.properties that turn versions on, with the version in a header. */
    static final List<String> HEADER = List.of("spring.mvc.apiversion.use.header=API-Version");

    static final List<String> HEADER_AND_DEFAULT =
            List.of(HEADER.getFirst(), "spring.mvc.apiversion.default=1");

    static ConfigurableApplicationContext start(Class<?> application, Class<?> controller,
            List<String> properties) {
        List<String> settings = new ArrayList<>(List.of(
                "--server.address=127.0.0.1",
                "--server.port=0",
                // Another lesson of this topic uses a database; this one has none.
                "--spring.autoconfigure.exclude="
                        + "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration"));
        properties.forEach(property -> settings.add("--" + property));
        List<Class<?>> sources = new ArrayList<>(List.of(application));
        if (controller != null) {
            sources.add(controller);
        }
        return new SpringApplicationBuilder(sources.toArray(Class<?>[]::new))
                .run(settings.toArray(String[]::new));
    }

    /** A GET, with the version the client asks for, or none. */
    static HttpResponse<String> get(
            ConfigurableApplicationContext app, String path, String version) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                + app.getEnvironment().getProperty("local.server.port") + path));
        if (version != null) {
            request.header("API-Version", version);
        }
        try (var http = HttpClient.newHttpClient()) {
            return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        }
    }
}
