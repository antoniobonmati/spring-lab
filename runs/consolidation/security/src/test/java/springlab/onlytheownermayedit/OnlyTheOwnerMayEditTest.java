package springlab.onlytheownermayedit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import springlab.Recording;
import springlab.security.Browser;
import springlab.security.Client;

/** Ben, then Ana, send a new text for Ana's note. Records the answers and what the note says. */
class OnlyTheOwnerMayEditTest {

    /** Each answer, and the text of Ana's note after that request. */
    record Edit(int status, String note) {}

    record Run(Edit ben, Edit ana) {}

    @Test
    void recordsWhoMayEditTheNoteOfAna() throws Exception {
        Run signedIn = run(AnyoneSignedIn.class);
        Run annotated = run(OwnerOnly.class);
        Run enabled = run(OwnerOnly.class, MethodSecurity.class);

        var overwritten = new Edit(200, "Ben was here");
        var ana = new Edit(200, "Call the dentist at 9");
        assertThat(signedIn).isEqualTo(new Run(overwritten, ana));
        // The annotation alone changes nothing.
        assertThat(annotated).isEqualTo(new Run(overwritten, ana));
        assertThat(enabled).isEqualTo(new Run(new Edit(403, "Call the dentist"), ana));

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("signedIn", signedIn);
        runs.put("annotated", annotated);
        runs.put("enabled", enabled);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("note", "Call the dentist");
        recording.put("runs", runs);
        recording.put("anyone", Recording.source(AnyoneSignedIn.class));
        recording.put("ownerOnly", Recording.source(OwnerOnly.class));
        recording.put("methodSecurity", Recording.source(MethodSecurity.class));
        recording.put("notes", Recording.source(Notes.class));
        var buildIt = "springlab.onlytheownermayedit.buildit.";
        for (String name : List.of("DraftSecurity", "Drafts", "DraftController")) {
            recording.put("build" + name, Recording.source(Class.forName(buildIt + name)));
        }
        Recording.save("only-the-owner-may-edit", recording);
    }

    private static Run run(Class<?>... classes) throws Exception {
        List<Class<?>> sources = new ArrayList<>(List.of(ShopApp.class, Users.class));
        sources.addAll(List.of(classes));
        try (var app = Client.start(sources.toArray(Class<?>[]::new))) {
            var notes = app.getBean(Notes.class);
            var ben = new Browser();
            ben.signIn(app, "ben", Users.PASSWORD);
            int bensAnswer = ben.put(app, "/notes/1", "Ben was here").statusCode();
            var first = new Edit(bensAnswer, notes.text(1));

            var ana = new Browser();
            ana.signIn(app, "ana", Users.PASSWORD);
            int anasAnswer = ana.put(app, "/notes/1", "Call the dentist at 9").statusCode();
            return new Run(first, new Edit(anasAnswer, notes.text(1)));
        }
    }
}
