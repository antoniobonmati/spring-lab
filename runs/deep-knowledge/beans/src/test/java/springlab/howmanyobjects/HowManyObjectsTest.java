package springlab.howmanyobjects;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.Recording;
import springlab.howmanyobjects.CartController.Answer;
import tools.jackson.databind.json.JsonMapper;

/** Runs the lesson for real, once for each scope, and records what happened for the site. */
class HowManyObjectsTest {

    record Run(int createdAtStartup, int created, List<Answer> requests, String config) {}

    @Test
    void recordsThreeRequestsWithEachScope() throws Exception {
        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("singleton", run(SingletonStore.class));
        runs.put("prototype", run(PrototypeStore.class));
        runs.put("request", run(RequestStore.class));

        // One object, so every visitor adds to the same cart.
        Run singleton = runs.get("singleton");
        assertThat(singleton.createdAtStartup()).isEqualTo(1);
        assertThat(singleton.created()).isEqualTo(1);
        assertThat(singleton.requests())
                .containsExactly(new Answer(1, 1, 1), new Answer(1, 1, 2), new Answer(1, 1, 3));

        // One object for each class that asks, so the header never sees what the panel adds.
        Run prototype = runs.get("prototype");
        assertThat(prototype.createdAtStartup()).isEqualTo(2);
        assertThat(prototype.created()).isEqualTo(2);
        assertThat(prototype.requests()).hasSize(3).allSatisfy(answer -> {
            assertThat(answer).isEqualTo(prototype.requests().getFirst());
            assertThat(answer.panelStore()).isNotEqualTo(answer.headerStore());
            assertThat(answer.shown()).isZero();
        });

        // One object for each request, shared by the panel and the header.
        Run request = runs.get("request");
        assertThat(request.createdAtStartup()).isZero();
        assertThat(request.created()).isEqualTo(3);
        assertThat(request.requests())
                .containsExactly(new Answer(1, 1, 1), new Answer(2, 2, 1), new Answer(3, 3, 1));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("store", Recording.source(CartStore.class));
        recording.put("panel", Recording.source(CartPanel.class));
        recording.put("freshPanel", Recording.source(FreshCartPanel.class));
        recording.put("withoutProxy", Recording.source(RequestStoreWithoutProxy.class));
        recording.put("visitCounter", Recording.source(VisitCounter.class));
        recording.put("leftPage", Recording.source(LeftPage.class));
        recording.put("rightPage", Recording.source(RightPage.class));
        Recording.save("how-many-objects", recording);
    }

    private static Run run(Class<?> store) throws Exception {
        try (var app = new SpringApplicationBuilder(CartApp.class, store).run("--server.address=127.0.0.1", "--server.port=0");
                var http = HttpClient.newHttpClient()) {
            AtomicInteger created = app.getBean(AtomicInteger.class);
            int createdAtStartup = created.get();
            var address = URI.create(
                    "http://127.0.0.1:" + app.getEnvironment().getProperty("local.server.port") + "/cart");
            var post = HttpRequest.newBuilder(address)
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();
            List<Answer> requests = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                var response = http.send(post, HttpResponse.BodyHandlers.ofString());
                assertThat(response.statusCode()).isEqualTo(200);
                requests.add(JsonMapper.shared().readValue(response.body(), Answer.class));
            }
            return new Run(createdAtStartup, created.get(), requests, Recording.source(store));
        }
    }
}
