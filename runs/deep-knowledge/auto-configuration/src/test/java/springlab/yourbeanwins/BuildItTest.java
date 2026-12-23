package springlab.yourbeanwins;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void step1YourOwnMapperLosesTheNamingSetting() throws Exception {
        assertThat(me(OwnJsonMapper.class)).isEqualTo("{\"firstName\":\"Ana\"}");
    }

    @Test
    void step2ACustomizerKeepsIt() throws Exception {
        assertThat(me(OwnCustomizer.class)).isEqualTo("{\"first_name\":\"Ana\"}");
    }

    private static String me(Class<?> yours) throws Exception {
        try (var app = new SpringApplicationBuilder(App.class, MeController.class, yours)
                .properties(YourBeanWinsTest.SETTING)
                .run("--server.address=127.0.0.1", "--server.port=0")) {
            return YourBeanWinsTest.get(app, "/me");
        }
    }
}
