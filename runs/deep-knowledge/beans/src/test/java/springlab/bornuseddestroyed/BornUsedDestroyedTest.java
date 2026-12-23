package springlab.bornuseddestroyed;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.Recording;

/** Runs one client, declared in three ways, and records what Spring calls on it. */
class BornUsedDestroyedTest {

    record Run(List<String> running, List<String> stopping, String config) {}

    @Test
    void recordsWhatSpringCalls() throws Exception {
        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("bean", run(DeclaredWithBean.class));
        runs.put("keptOpen", run(KeptOpen.class));
        runs.put("imported", run(DeclaredWithImport.class));

        assertThat(runs.values()).allSatisfy(
                run -> assertThat(run.running()).containsExactly("constructor", "send()"));
        // It has close(), shutdown() and stop(). Nobody asked for any of them.
        assertThat(runs.get("bean").stopping()).containsExactly("close()");
        assertThat(runs.get("keptOpen").stopping()).isEmpty();
        assertThat(runs.get("imported").stopping()).isEmpty();

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("client", Recording.source(MailClient.class));
        recording.put("callbacks", EveryCallbackRun.run());
        recording.put("reportFile", Recording.source(ReportFile.class));
        recording.put("reportConfig", Recording.source(ReportConfig.class));
        Recording.save("born-used-destroyed", recording);
    }

    private static Run run(Class<?> declaration) throws Exception {
        ConfigurableApplicationContext app = new SpringApplicationBuilder(MailApp.class, declaration)
                .web(WebApplicationType.NONE)
                .run();
        Calls calls = app.getBean(Calls.class);
        List<String> running = calls.names();
        app.close();
        List<String> all = calls.names();
        return new Run(running, all.subList(running.size(), all.size()), Recording.source(declaration));
    }
}
