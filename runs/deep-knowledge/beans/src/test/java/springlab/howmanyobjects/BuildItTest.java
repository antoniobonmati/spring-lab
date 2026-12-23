package springlab.howmanyobjects;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.annotation.Import;
import org.springframework.context.support.GenericApplicationContext;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @Import({LeftPage.class, RightPage.class})
    static class Pages {}

    @Test
    void step1WithoutTheScopeLineBothPagesCountTogether() throws Exception {
        var app = new SpringApplicationBuilder(Pages.class)
                .initializers(context -> ((GenericApplicationContext) context)
                        .registerBean(VisitCounter.class, bean -> bean.setScope("singleton")));
        assertThat(visitLeftLeftRight(app)).containsExactly("1", "2", "3");
    }

    @Test
    void step2WithTheScopeLineEachPageHasItsOwnCount() throws Exception {
        var app = new SpringApplicationBuilder(Pages.class, VisitCounter.class);
        assertThat(visitLeftLeftRight(app)).containsExactly("1", "2", "1");
    }

    private static List<String> visitLeftLeftRight(SpringApplicationBuilder builder) throws Exception {
        try (var app = builder.run("--server.address=127.0.0.1", "--server.port=0");
                var http = HttpClient.newHttpClient()) {
            String root = "http://127.0.0.1:" + app.getEnvironment().getProperty("local.server.port");
            List<String> shown = new ArrayList<>();
            for (String page : List.of("/left", "/left", "/right")) {
                var get = HttpRequest.newBuilder(URI.create(root + page)).build();
                shown.add(http.send(get, HttpResponse.BodyHandlers.ofString()).body());
            }
            return shown;
        }
    }
}
