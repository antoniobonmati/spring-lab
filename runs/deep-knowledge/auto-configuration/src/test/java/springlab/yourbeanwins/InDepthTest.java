package springlab.yourbeanwins;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    static class MailExecutor {
        @Bean(destroyMethod = "shutdown")
        Executor mail() {
            return Executors.newSingleThreadExecutor();
        }
    }

    @Test
    void anyExecutorBeanOfYoursRemovesBootsTaskExecutor() {
        try (var app = start(App.class)) {
            assertThat(app.containsBean("applicationTaskExecutor")).isTrue();
        }
        try (var app = start(App.class, MailExecutor.class)) {
            assertThat(app.containsBean("applicationTaskExecutor")).isFalse();
        }
    }

    static class CamelCase {
        @Bean
        JsonMapperBuilderCustomizer camelCase() {
            return builder -> builder.propertyNamingStrategy(PropertyNamingStrategies.LOWER_CAMEL_CASE);
        }
    }

    @Test
    void aCustomizerRunsAfterTheSettingsAndSoWinsOverThem() {
        try (var app = start(App.class, CamelCase.class)) {
            assertThat(app.getBean(JsonMapper.class).writeValueAsString(new Person("Ana", "An")))
                    .isEqualTo("{\"firstName\":\"Ana\",\"nickName\":\"An\"}");
        }
    }

    @Test
    void yourClassesAreRegisteredBeforeTheAutoConfiguredOnes() {
        try (var app = start(App.class, OwnObjectMapper.class)) {
            var names = List.of(app.getBeanDefinitionNames());
            assertThat(names.indexOf("mapper")).isLessThan(names.indexOf("jacksonJsonMapper"));
        }
    }

    @Test
    void forcingTheTaskExecutorKeepsItBesideYours() {
        try (var app = new SpringApplicationBuilder(App.class, MailExecutor.class)
                .web(WebApplicationType.NONE)
                .run("--spring.task.execution.mode=force")) {
            assertThat(app.containsBean("applicationTaskExecutor")).isTrue();
        }
    }

    private static ConfigurableApplicationContext start(Class<?>... classes) {
        return new SpringApplicationBuilder(classes)
                .web(WebApplicationType.NONE)
                .properties(YourBeanWinsTest.SETTING)
                .run();
    }
}
