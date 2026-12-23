package springlab.whyisthisbeanhere;

import static org.assertj.core.api.Assertions.assertThat;

import javax.sql.DataSource;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.beans.factory.annotation.Qualifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.JdbcTemplateAutoConfiguration;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;

/** Proves what the lesson's "In depth" says. */
@ExtendWith(OutputCaptureExtension.class)
class InDepthTest {

    static class Reports {
        @Bean(defaultCandidate = false)
        DataSource reports() {
            return DataSourceBuilder.create().url("jdbc:h2:mem:reports").build();
        }
    }

    @Test
    void aDataSourceThatIsNoDefaultCandidateLeavesBootsInPlace() {
        try (var app = start(new Class<?>[] {App.class, Reports.class})) {
            assertThat(app.getBeanNamesForType(DataSource.class)).containsExactlyInAnyOrder("reports", "dataSource");
            assertThat(app.getBean(JdbcTemplate.class).getDataSource()).isSameAs(app.getBean("dataSource"));
        }
    }

    @Test
    void debugPrintsTheReport(CapturedOutput output) {
        start(new Class<?>[] {App.class, TwoDataSources.class}, "--debug").close();
        assertThat(output.getOut()).contains("CONDITIONS EVALUATION REPORT", "found multiple beans");
    }

    @Test
    void anAutoConfigurationCanBeExcluded() {
        try (var app = start(new Class<?>[] {App.class},
                "--spring.autoconfigure.exclude=" + JdbcTemplateAutoConfiguration.class.getName())) {
            assertThat(app.getBeanNamesForType(JdbcTemplate.class)).isEmpty();
            assertThat(app.getBeanNamesForType(DataSource.class)).containsExactly("dataSource");
        }
    }

    @Test
    void withoutTheClassOnTheClasspathThereIsNoBean() {
        var runner = new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(DataSourceAutoConfiguration.class, JdbcTemplateAutoConfiguration.class));
        runner.run(app -> assertThat(app).hasSingleBean(JdbcTemplate.class));
        runner.withClassLoader(new FilteredClassLoader(JdbcTemplate.class))
                .run(app -> assertThat(app).hasNotFailed().doesNotHaveBean("jdbcTemplate"));
    }

    static class Reading {
        final DataSource dataSource;

        Reading(@Qualifier("reports") DataSource dataSource) {
            this.dataSource = dataSource;
        }
    }

    @Test
    void aQualifierStillInjectsTheDataSourceThatIsNoDefaultCandidate() {
        try (var app = start(new Class<?>[] {App.class, Reports.class, Reading.class})) {
            assertThat(app.getBean(Reading.class).dataSource).isSameAs(app.getBean("reports"));
        }
    }

    @SpringBootApplication(scanBasePackages = "nothing.here", exclude = JdbcTemplateAutoConfiguration.class)
    static class Excluding {}

    @Test
    void theExcludeAttributeLeavesAnAutoConfigurationOut() {
        try (var app = start(new Class<?>[] {Excluding.class})) {
            assertThat(app.getBeanNamesForType(JdbcTemplate.class)).isEmpty();
        }
    }

    private static ConfigurableApplicationContext start(Class<?>[] classes, String... arguments) {
        return new SpringApplicationBuilder(classes).web(WebApplicationType.NONE).run(arguments);
    }
}
