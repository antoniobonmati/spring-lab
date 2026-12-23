package springlab.letthebrowserin;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpResponse;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.letthebrowserin.buildit.BookApp;
import springlab.security.Client;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void onlyTheFrontEndMayCall() throws Exception {
        try (var app = LetTheBrowserInTest.start(UUID.randomUUID().toString(), BookApp.class)) {
            var allowed = preflight(app, "http://localhost:4200");
            assertThat(allowed.statusCode()).isEqualTo(200);
            assertThat(allowed.headers().firstValue("Access-Control-Allow-Origin"))
                    .contains("http://localhost:4200");

            assertThat(preflight(app, "http://localhost:5000").statusCode()).isEqualTo(403);
        }
    }

    /** The request of the curl line, with the two headers it sends. */
    private static HttpResponse<String> preflight(
            ConfigurableApplicationContext app, String origin) throws Exception {
        return Client.send(app, "OPTIONS", "/books",
                "Origin", origin, "Access-Control-Request-Method", "GET");
    }
}
