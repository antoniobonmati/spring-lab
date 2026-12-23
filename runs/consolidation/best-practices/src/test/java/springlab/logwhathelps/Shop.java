package springlab.logwhathelps;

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

    static ConfigurableApplicationContext start(List<Class<?>> sources, String... properties) {
        // Spring Boot keeps a pattern set by an earlier application of the same test run.
        System.clearProperty("CONSOLE_LOG_PATTERN");
        System.clearProperty("CONSOLE_LOG_STRUCTURED_FORMAT");
        List<String> settings =
                new ArrayList<>(List.of("--server.address=127.0.0.1", "--server.port=0"));
        for (String property : properties) {
            settings.add("--" + property);
        }
        return new SpringApplicationBuilder(sources.toArray(Class<?>[]::new))
                .run(settings.toArray(String[]::new));
    }

    static int post(ConfigurableApplicationContext app, String path) throws Exception {
        var url = URI.create("http://127.0.0.1:"
                + app.getEnvironment().getProperty("local.server.port") + path);
        var request = HttpRequest.newBuilder(url).POST(HttpRequest.BodyPublishers.noBody());
        try (var http = HttpClient.newHttpClient()) {
            return http.send(request.build(), HttpResponse.BodyHandlers.discarding())
                    .statusCode();
        }
    }
}
