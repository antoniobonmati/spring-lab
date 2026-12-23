package springlab.afreshobjecteverytime;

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
import org.springframework.context.annotation.Scope;
import org.springframework.context.annotation.ScopedProxyMode;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class Web {}

    @Scope(value = "prototype", proxyMode = ScopedProxyMode.TARGET_CLASS)
    static class ProxiedNote extends Note {}

    @RestController
    static class Direct {
        private final Note note;

        Direct(Note note) {
            this.note = note;
        }

        @GetMapping("/note")
        int write() {
            note.add("tea");
            note.add("cake");
            return note.size();
        }
    }

    @Test
    void step1ThroughAProxyTheNoteIsAlwaysEmpty() throws Exception {
        assertThat(reload(ProxiedNote.class, Direct.class)).containsExactly("0", "0");
    }

    @Test
    void step2WithAnObjectProviderEveryRequestWritesItsOwnNote() throws Exception {
        assertThat(reload(Note.class, NoteController.class)).containsExactly("2", "2");
    }

    private static List<String> reload(Class<?> note, Class<?> controller) throws Exception {
        try (var app = new SpringApplicationBuilder(Web.class, note, controller).run("--server.address=127.0.0.1", "--server.port=0");
                var http = HttpClient.newHttpClient()) {
            var get = HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                            + app.getEnvironment().getProperty("local.server.port") + "/note"))
                    .build();
            List<String> shown = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                shown.add(http.send(get, HttpResponse.BodyHandlers.ofString()).body());
            }
            return shown;
        }
    }
}
