package springlab.threadsthatcostlittle;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.testing.Database;
import springlab.threadsthatcostlittle.buildit.App;
import springlab.threadsthatcostlittle.buildit.WhoAmI;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    /** The solution's application.properties. */
    static final String VIRTUAL_THREADS = "spring.threads.virtual.enabled=true";

    @Test
    void theRequestRunsOnAVirtualThreadOnlyWithTheSetting() throws Exception {
        assertThat(ask("--" + VIRTUAL_THREADS)).startsWith("VirtualThread[");
        assertThat(ask()).startsWith("Thread[");
    }

    private static String ask(String... more) throws Exception {
        try (var app = new SpringApplicationBuilder(App.class, WhoAmI.class)
                        .run(Database.empty().settings(more));
                var http = HttpClient.newHttpClient()) {
            var uri = URI.create(
                    "http://127.0.0.1:" + app.getEnvironment().getProperty("local.server.port") + "/thread");
            return http.send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofString())
                    .body();
        }
    }
}
