package springlab.security;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import org.springframework.web.context.support.StandardServletEnvironment;

/** Starts an application of this topic and calls it as an API client does. */
public final class Client {

    private Client() {}

    public static ConfigurableApplicationContext start(Class<?>... sources) {
        return new SpringApplicationBuilder(sources)
                .run("--server.address=127.0.0.1", "--server.port=0");
    }

    /** Starts it with these in its environment, as a shell would give them. */
    public static ConfigurableApplicationContext startWithVariables(
            Class<?> source, Map<String, Object> variables) {
        var environment = new StandardServletEnvironment();
        environment.getPropertySources().replace("systemEnvironment",
                new SystemEnvironmentPropertySource("systemEnvironment", variables));
        return new SpringApplicationBuilder(source)
                .environment(environment)
                .run("--server.address=127.0.0.1", "--server.port=0");
    }

    public static URI address(ConfigurableApplicationContext app, String path) {
        return URI.create("http://127.0.0.1:"
                + app.getEnvironment().getProperty("local.server.port") + path);
    }

    /** Sends a request without a body, asking for JSON, with any more headers in pairs. */
    public static HttpResponse<String> send(
            ConfigurableApplicationContext app, String method, String path, String... headers)
            throws Exception {
        List<String> all = new ArrayList<>(List.of("Accept", "application/json"));
        all.addAll(List.of(headers));
        var request = HttpRequest.newBuilder(address(app, path))
                .method(method, HttpRequest.BodyPublishers.noBody());
        for (int i = 0; i < all.size(); i += 2) {
            request.setHeader(all.get(i), all.get(i + 1));
        }
        try (var http = HttpClient.newHttpClient()) {
            return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        }
    }

    /** The value of an Authorization header for HTTP Basic. */
    public static String basic(String name, String password) {
        return "Basic " + Base64.getEncoder()
                .encodeToString((name + ":" + password).getBytes(StandardCharsets.UTF_8));
    }
}
