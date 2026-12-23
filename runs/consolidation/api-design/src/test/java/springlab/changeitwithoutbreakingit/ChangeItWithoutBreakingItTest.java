package springlab.changeitwithoutbreakingit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import springlab.Recording;

/** An old app and a new one call three releases of the same API. Records what each gets. */
class ChangeItWithoutBreakingItTest {

    /** One request: the version it asked for, the status, and the body when the answer is 200. */
    record Call(String version, int status, String body) {}

    record Run(List<String> properties, Call oldApp, Call newApp) {}

    private static final String NAMES =
            "[{\"id\":1,\"name\":\"Mug\",\"price\":10},{\"id\":2,\"name\":\"Teapot\",\"price\":25}]";
    private static final String TITLES = NAMES.replace("name", "title");

    @Test
    void recordsWhatTheTwoAppsGet() throws Exception {
        Run renamed = run(Renamed.class, List.of());
        Run versioned = run(Versioned.class, Shop.HEADER);
        Run defaulted = run(Versioned.class, Shop.HEADER_AND_DEFAULT);

        assertThat(renamed.oldApp()).isEqualTo(new Call(null, 200, TITLES));
        assertThat(renamed.newApp()).isEqualTo(new Call("2", 200, TITLES));
        assertThat(versioned.oldApp()).isEqualTo(new Call(null, 400, null));
        assertThat(versioned.newApp()).isEqualTo(new Call("2", 200, TITLES));
        assertThat(defaulted.oldApp()).isEqualTo(new Call(null, 200, NAMES));
        assertThat(defaulted.newApp()).isEqualTo(new Call("2", 200, TITLES));

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("renamed", renamed);
        runs.put("versioned", versioned);
        runs.put("defaulted", defaulted);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("renamed", Recording.source(Renamed.class));
        recording.put("versioned", Recording.source(Versioned.class));
        recording.put("v1", Recording.source(ProductV1.class));
        recording.put("v2", Recording.source(ProductV2.class));
        recording.put("properties", String.join("\n", Shop.HEADER_AND_DEFAULT));
        recording.put("bookController",
                Recording.source(springlab.changeitwithoutbreakingit.buildit.BookController.class));
        Recording.save("change-it-without-breaking-it", recording);
    }

    private static Run run(Class<?> controller, List<String> properties) throws Exception {
        try (var app = Shop.start(ShopApp.class, controller, properties)) {
            return new Run(properties, call(app, null), call(app, "2"));
        }
    }

    private static Call call(
            org.springframework.context.ConfigurableApplicationContext app, String version)
            throws Exception {
        var response = Shop.get(app, "/products", version);
        int status = response.statusCode();
        return new Call(version, status, status == 200 ? response.body() : null);
    }
}
