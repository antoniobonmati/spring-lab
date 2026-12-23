package springlab.writeyourownstarter;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import springlab.greeting.Greeter;
import springlab.greeting.GreetingAutoConfiguration;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @Test
    void aContextRunnerTestsTheStarterWithoutAnApplication() {
        var runner = new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(GreetingAutoConfiguration.class));
        runner.run(context -> assertThat(context).hasBean("starterGreeter"));
        // The runner reads your configuration first, as Spring Boot does.
        runner.withBean("frenchGreeter", Greeter.class, () -> () -> "Bonjour")
                .run(context -> assertThat(context).doesNotHaveBean("starterGreeter"));
    }

    @AutoConfiguration
    static class Clock {
        @Bean
        String time() {
            return "noon";
        }
    }

    /** Sorted before Clock by name, so without "after" it looks too early. */
    @AutoConfiguration
    static class Alarm {
        @Bean
        @ConditionalOnBean(String.class)
        Integer ring() {
            return 1;
        }
    }

    @AutoConfiguration(after = Clock.class)
    static class LateAlarm {
        @Bean
        @ConditionalOnBean(String.class)
        Integer ring() {
            return 1;
        }
    }

    @Test
    void aConditionOnAnotherAutoConfigurationNeedsAfter() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(Clock.class, Alarm.class))
                .run(context -> assertThat(context).doesNotHaveBean("ring"));
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(Clock.class, LateAlarm.class))
                .run(context -> assertThat(context).hasBean("ring"));
    }

    @AutoConfiguration
    @ConditionalOnProperty(name = "greeting.enabled", matchIfMissing = true)
    static class Switchable {
        @Bean
        String banner() {
            return "welcome";
        }
    }

    @Test
    void aPropertyCanSwitchTheStarterOff() {
        var runner = new ApplicationContextRunner().withConfiguration(AutoConfigurations.of(Switchable.class));
        runner.run(context -> assertThat(context).hasBean("banner"));
        runner.withPropertyValues("greeting.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean("banner"));
    }
}
