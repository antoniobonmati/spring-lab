package springlab.namesforresources;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.Recording;

/** The same four requests to two ways of naming the order. Records what each one did to it. */
class NamesForResourcesTest {

    /** One request: its answer, the Allow header if there was one, and whether order 7 is gone. */
    record Answer(String method, int status, String allow, boolean deleted) {}

    record Run(String address, List<Answer> answers) {}

    private static final List<String> METHODS = List.of("GET", "POST", "PUT", "DELETE");

    @Test
    void recordsWhatEachRequestDoes() throws Exception {
        Run verbs = run(springlab.namesforresources.verbs.OrderController.class, "/deleteOrder?id=7");
        Run resources =
                run(springlab.namesforresources.resources.OrderController.class, "/orders/7");

        assertThat(verbs.answers()).containsExactly(
                new Answer("GET", 200, null, true),
                new Answer("POST", 200, null, true),
                new Answer("PUT", 200, null, true),
                new Answer("DELETE", 200, null, true));
        assertThat(resources.answers()).containsExactly(
                new Answer("GET", 200, null, false),
                new Answer("POST", 405, "DELETE, GET", false),
                new Answer("PUT", 405, "DELETE, GET", false),
                new Answer("DELETE", 204, null, true));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("verbs", verbs);
        runs.put("resources", resources);
        recording.put("runs", runs);
        recording.put("verbs", Recording.source(
                springlab.namesforresources.verbs.OrderController.class));
        recording.put("resources", Recording.source(
                springlab.namesforresources.resources.OrderController.class));
        recording.put("orders", Recording.source(Orders.class));
        recording.put("book",
                Recording.source(springlab.namesforresources.buildit.BookController.class));
        Recording.save("names-for-resources", recording);
    }

    /** A new application for each request, so every one of them finds the order there. */
    private static Run run(Class<?> controller, String address) throws Exception {
        List<Answer> answers = new ArrayList<>();
        for (String method : METHODS) {
            try (var app = new SpringApplicationBuilder(ShopApp.class, Orders.class, controller)
                            .run(Shop.SETTINGS);
                    var http = HttpClient.newHttpClient()) {
                var response = http.send(
                        HttpRequest.newBuilder(Shop.address(app, address))
                                .method(method, HttpRequest.BodyPublishers.noBody())
                                .build(),
                        HttpResponse.BodyHandlers.discarding());
                answers.add(new Answer(
                        method,
                        response.statusCode(),
                        response.headers().firstValue("Allow").map(Shop::sorted).orElse(null),
                        app.getBean(Orders.class).get(7) == null));
            }
        }
        return new Run(address, answers);
    }
}
