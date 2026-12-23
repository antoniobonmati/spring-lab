package springlab.yourbeanwins;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.autoconfigure.condition.ConditionEvaluationReport;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerAdapter;
import springlab.Recording;
import tools.jackson.databind.ObjectMapper;

/** Starts one application with each way of having a say over JSON, and asks it for /me. */
class YourBeanWinsTest {

    static final String SETTING = "spring.jackson.property-naming-strategy=SNAKE_CASE";

    /** A mapper bean: whose it is, and whether the web layer writes with it. */
    record Mapper(String name, boolean boots, boolean primary, boolean used) {}

    /** What /me answered, the mapper beans there were, and what the report says about Boot's. */
    record Run(String body, List<Mapper> mappers, boolean bootMade, String report) {}

    @Test
    void recordsWhichMapperAnswers() throws Exception {
        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("none", run(App.class));
        runs.put("jsonMapper", run(App.class, OwnJsonMapper.class));
        runs.put("objectMapper", run(App.class, OwnObjectMapper.class));
        runs.put("customizer", run(App.class, OwnCustomizer.class));

        assertThat(runs.get("none").body()).isEqualTo("{\"first_name\":\"Ana\",\"nick_name\":null}");
        // Your mapper replaces Boot's, and the naming setting goes with it.
        assertThat(runs.get("jsonMapper").body()).isEqualTo("{\"firstName\":\"Ana\"}");
        assertThat(runs.get("jsonMapper").bootMade()).isFalse();
        assertThat(runs.get("jsonMapper").mappers()).containsExactly(new Mapper("mapper", false, false, true));
        // Declared as ObjectMapper: Boot does not see it, makes its own and that one is primary.
        assertThat(runs.get("objectMapper").body()).isEqualTo(runs.get("none").body());
        assertThat(runs.get("objectMapper").bootMade()).isTrue();
        assertThat(runs.get("objectMapper").mappers()).containsExactlyInAnyOrder(
                new Mapper("mapper", false, false, false), new Mapper("jacksonJsonMapper", true, true, true));
        // A customizer changes Boot's mapper and keeps the setting.
        assertThat(runs.get("customizer").body()).isEqualTo("{\"first_name\":\"Ana\"}");
        assertThat(runs.get("customizer").bootMade()).isTrue();

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("setting", SETTING);
        recording.put("runs", runs);
        recording.put("person", Recording.source(Person.class));
        recording.put("controller", Recording.source(MeController.class));
        recording.put("jsonMapper", Recording.source(OwnJsonMapper.class));
        recording.put("objectMapper", Recording.source(OwnObjectMapper.class));
        recording.put("customizer", Recording.source(OwnCustomizer.class));
        Recording.save("your-bean-wins", recording);
    }

    private static Run run(Class<?>... classes) throws Exception {
        var app = new SpringApplicationBuilder(classes)
                .sources(MeController.class)
                .properties(SETTING);
        try (var context = app.run("--server.address=127.0.0.1", "--server.port=0")) {
            var report = report(context);
            return new Run(get(context, "/me"), mappers(context), report.matched(), report.message());
        }
    }

    private record Report(boolean matched, String message) {}

    private static Report report(ConfigurableApplicationContext context) {
        var found = ConditionEvaluationReport.get(context.getBeanFactory())
                .getConditionAndOutcomesBySource().entrySet().stream()
                .filter(entry -> entry.getKey().endsWith("#jacksonJsonMapper"))
                .flatMap(entry -> entry.getValue().stream())
                .filter(outcome -> outcome.getOutcome().getMessage().startsWith("@ConditionalOnMissingBean"))
                .findFirst()
                .orElseThrow()
                .getOutcome();
        return new Report(found.isMatch(), found.getMessage());
    }

    private static List<Mapper> mappers(ConfigurableApplicationContext context) {
        ConfigurableListableBeanFactory beans = context.getBeanFactory();
        Object used = context.getBean("requestMappingHandlerAdapter", RequestMappingHandlerAdapter.class)
                .getMessageConverters().stream()
                .filter(JacksonJsonHttpMessageConverter.class::isInstance)
                .map(converter -> ((JacksonJsonHttpMessageConverter) converter).getMapper())
                .findFirst()
                .orElseThrow();
        return Arrays.stream(context.getBeanNamesForType(ObjectMapper.class))
                .map(name -> new Mapper(
                        name,
                        name.equals("jacksonJsonMapper"),
                        beans.getBeanDefinition(name).isPrimary(),
                        context.getBean(name) == used))
                .toList();
    }

    static String get(ConfigurableApplicationContext context, String path) throws Exception {
        var get = HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                        + context.getEnvironment().getProperty("local.server.port") + path))
                .build();
        try (var http = HttpClient.newHttpClient()) {
            return http.send(get, HttpResponse.BodyHandlers.ofString()).body();
        }
    }
}
