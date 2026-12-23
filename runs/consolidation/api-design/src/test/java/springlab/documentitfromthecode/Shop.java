package springlab.documentitfromthecode;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** How the tests of this lesson start an application and read what it says about itself. */
final class Shop {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    static ConfigurableApplicationContext start(List<Class<?>> sources, String... more) {
        List<String> settings = new ArrayList<>(List.of(
                "--server.address=127.0.0.1",
                "--server.port=0",
                // Another lesson of this topic uses a database; this one has none.
                "--spring.autoconfigure.exclude="
                        + "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration"));
        settings.addAll(List.of(more));
        return new SpringApplicationBuilder(sources.toArray(Class<?>[]::new))
                .run(settings.toArray(String[]::new));
    }

    static HttpResponse<String> get(ConfigurableApplicationContext app, String path)
            throws Exception {
        try (var http = HttpClient.newHttpClient()) {
            return http.send(
                    HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                                    + app.getEnvironment().getProperty("local.server.port") + path))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
        }
    }

    /** The document springdoc builds. */
    static JsonNode document(ConfigurableApplicationContext app) throws Exception {
        return JSON.readTree(get(app, "/v3/api-docs").body());
    }

    /** For each GET address of the document, the statuses it says the address can answer. */
    static Map<String, List<String>> promises(JsonNode document) {
        Map<String, List<String>> promises = new LinkedHashMap<>();
        document.get("paths").propertyNames().stream().sorted().forEach(path -> promises.put(
                path,
                document.get("paths").get(path).get("get").get("responses").propertyNames().stream()
                        .sorted()
                        .toList()));
        return promises;
    }
}
