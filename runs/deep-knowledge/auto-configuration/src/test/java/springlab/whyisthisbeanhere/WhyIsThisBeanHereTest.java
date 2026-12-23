package springlab.whyisthisbeanhere;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.condition.ConditionEvaluationReport;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.TransactionManager;
import springlab.Recording;

/** Starts the same application with three sets of DataSource beans and records why each bean is there. */
class WhyIsThisBeanHereTest {

    /** A DataSource bean: whose it is, and whether it is marked primary. */
    record Source(String name, boolean boots, boolean primary) {}

    /** One condition that Spring Boot evaluated, as its report words it. */
    record Check(String condition, boolean matched, String message) {}

    record Run(List<Source> dataSources, List<Check> checks, int jdbcTemplates, int transactionManagers) {}

    private static final String JDBC_TEMPLATE =
            "org.springframework.boot.jdbc.autoconfigure.JdbcTemplateAutoConfiguration";

    @Test
    void recordsWhyTheJdbcTemplateIsThereOrNot() throws Exception {
        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("none", run(App.class));
        runs.put("two", run(App.class, TwoDataSources.class));
        runs.put("primary", run(App.class, OnePrimary.class));

        assertThat(runs.get("none").jdbcTemplates()).isEqualTo(1);
        assertThat(runs.get("none").dataSources()).containsExactly(new Source("dataSource", true, false));

        // Two DataSources and no primary one: no JdbcTemplate and no transaction manager.
        assertThat(runs.get("two").jdbcTemplates()).isZero();
        assertThat(runs.get("two").transactionManagers()).isZero();
        assertThat(runs.get("two").dataSources()).extracting(Source::boots).containsExactly(false, false);
        assertThat(runs.get("two").checks())
                .filteredOn(check -> !check.matched())
                .singleElement()
                .satisfies(check -> {
                    assertThat(check.condition()).isEqualTo("@ConditionalOnSingleCandidate(DataSource)");
                    assertThat(check.message()).contains("found multiple beans", "orders", "reports");
                });

        assertThat(runs.get("primary").jdbcTemplates()).isEqualTo(1);
        assertThat(runs.get("primary").transactionManagers()).isEqualTo(1);
        assertThat(runs.get("primary").checks()).allMatch(Check::matched);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("imports", jdbcImports());
        recording.put("two", Recording.source(TwoDataSources.class));
        recording.put("primary", Recording.source(OnePrimary.class));
        recording.put("app", Recording.source(App.class));
        recording.put("controller", Recording.source(DatabaseController.class));
        Recording.save("why-is-this-bean-here", recording);
    }

    private static Run run(Class<?>... classes) {
        var app = new SpringApplicationBuilder(classes).web(WebApplicationType.NONE);
        try (var context = app.run()) {
            var beans = context.getBeanFactory();
            var dataSources = Arrays.stream(context.getBeanNamesForType(DataSource.class))
                    .map(name -> new Source(
                            name,
                            beans.getBeanDefinition(name).getResourceDescription() != null
                                    && beans.getBeanDefinition(name).getResourceDescription().contains("org/springframework/boot"),
                            beans.getBeanDefinition(name).isPrimary()))
                    .toList();
            return new Run(
                    dataSources,
                    checks(context),
                    context.getBeanNamesForType(JdbcTemplate.class).length,
                    context.getBeanNamesForType(TransactionManager.class).length);
        }
    }

    /** What Spring Boot checked before it made, or did not make, its JdbcTemplate. */
    private static List<Check> checks(ConfigurableApplicationContext context) {
        var bySource = ConditionEvaluationReport.get(context.getBeanFactory())
                .getConditionAndOutcomesBySource();
        List<Check> checks = new ArrayList<>();
        for (String source : List.of(JDBC_TEMPLATE, "org.springframework.boot.jdbc.autoconfigure.JdbcTemplateConfiguration")) {
            var outcomes = bySource.get(source);
            if (outcomes == null) {
                continue;
            }
            for (var outcome : outcomes) {
                String message = outcome.getOutcome().getMessage();
                checks.add(new Check(
                        name(message), outcome.getOutcome().isMatch(), message));
            }
        }
        return checks;
    }

    /** "@ConditionalOnSingleCandidate (types: javax.sql.DataSource; ...) ..." becomes its annotation and type. */
    private static String name(String message) {
        String annotation = message.substring(0, message.indexOf(' '));
        var type = java.util.regex.Pattern.compile("(?:types: |class )'?(?:[\\w.]+\\.)?(\\w+)").matcher(message);
        return annotation + (type.find() ? "(" + type.group(1) + ")" : "");
    }

    /** The auto-configurations that spring-boot-jdbc lists, read from its jar. */
    private static List<String> jdbcImports() throws IOException {
        String list = "META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports";
        for (URL url : Collections.list(WhyIsThisBeanHereTest.class.getClassLoader().getResources(list))) {
            if (url.getPath().contains("/spring-boot-jdbc-")) {
                try (var reader = new BufferedReader(new InputStreamReader(url.openStream(), StandardCharsets.UTF_8))) {
                    return reader.lines().filter(line -> !line.isBlank()).toList();
                }
            }
        }
        throw new IllegalStateException("No list in spring-boot-jdbc");
    }
}
