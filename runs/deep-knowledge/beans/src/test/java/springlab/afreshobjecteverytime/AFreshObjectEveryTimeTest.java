package springlab.afreshobjecteverytime;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import springlab.Recording;

/** Calls write() twice on each desk and records which Draft object answered each call. */
class AFreshObjectEveryTimeTest {

    record Run(
            String standIn,
            int madeAtStartup,
            List<Integer> returned,
            List<List<String>> drafts,
            String declaration,
            String desk) {}

    @Test
    void recordsThreeWaysToAskForADraft() throws Exception {
        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("proxy", run(ProxiedDraft.class, ProxyDesk.class));
        runs.put("provider", run(PrototypeDraft.class, ProviderDesk.class));
        runs.put("lookup", run(PrototypeDraft.class, LookupDesk.class));

        List<String> oneWrite = List.of("add(\"tea\")", "add(\"cake\")", "size()");
        // One object for each method call, so size() asks an empty one.
        Run proxy = runs.get("proxy");
        assertThat(proxy.standIn()).isEqualTo("Draft$$SpringCGLIB");
        assertThat(proxy.returned()).containsExactly(0, 0);
        assertThat(proxy.drafts()).hasSize(6).allSatisfy(calls -> assertThat(calls).hasSize(1));

        // One object for each time the code asks.
        for (String asks : List.of("provider", "lookup")) {
            Run run = runs.get(asks);
            assertThat(run.returned()).as(asks).containsExactly(2, 2);
            assertThat(run.drafts()).as(asks).containsExactly(oneWrite, oneWrite);
        }
        assertThat(runs.get("provider").standIn()).isEqualTo("DependencyObjectProvider");
        assertThat(runs.get("lookup").standIn()).isEqualTo("LookupDesk$$SpringCGLIB");
        assertThat(runs.values()).allSatisfy(run -> assertThat(run.madeAtStartup()).isZero());

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("draft", Recording.source(Draft.class));
        recording.put("note", Recording.source(Note.class));
        recording.put("noteController", Recording.source(NoteController.class));
        Recording.save("a-fresh-object-every-time", recording);
    }

    private static Run run(Class<?> declaration, Class<? extends Desk> type) throws Exception {
        try (var app = new AnnotationConfigApplicationContext(Journal.class, declaration, type)) {
            Journal journal = app.getBean(Journal.class);
            int madeAtStartup = journal.drafts().size();
            Desk desk = app.getBean(Desk.class);
            // What Spring made so that asking can happen: in the desk, or the desk itself.
            String standIn = standIn(desk);
            List<Integer> returned = List.of(desk.write(), desk.write());
            return new Run(standIn, madeAtStartup, returned, journal.drafts(),
                    Recording.source(declaration), Recording.source(type));
        }
    }

    private static String standIn(Desk desk) throws Exception {
        Object made = desk;
        if (!(desk instanceof LookupDesk)) {
            var field = desk.getClass().getDeclaredFields()[0];
            field.setAccessible(true);
            made = field.get(desk);
        }
        // The number Spring appends counts generated classes, so it is left out.
        return made.getClass().getSimpleName().replaceAll("\\$\\$\\d+$", "");
    }
}
