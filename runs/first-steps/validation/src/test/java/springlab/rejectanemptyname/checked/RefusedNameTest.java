package springlab.rejectanemptyname.checked;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import springlab.Web;
import springlab.rejectanemptyname.Guest;

/** What else the page says about a refused name. */
@ExtendWith(OutputCaptureExtension.class)
@SpringBootTest(
        classes = RefusedNameTest.App.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"server.address=127.0.0.1", "spring.web.locale=en", "spring.web.locale-resolver=fixed"})
class RefusedNameTest {

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @Import({GuestController.class, Rules.class})
    static class App {}

    record NotNullName(@NotNull String name) {}

    record NotEmptyName(@NotEmpty String name) {}

    record NotBlankName(@NotBlank String name) {}

    @RestController
    static class Rules {
        @PostMapping("/not-null")
        String notNull(@Valid @RequestBody NotNullName body) {
            return "ok";
        }

        @PostMapping("/not-empty")
        String notEmpty(@Valid @RequestBody NotEmptyName body) {
            return "ok";
        }

        @PostMapping("/not-blank")
        String notBlank(@Valid @RequestBody NotBlankName body) {
            return "ok";
        }
    }

    @Autowired
    ConfigurableApplicationContext server;

    @MockitoSpyBean
    GuestController controller;

    @Test
    void theMethodNeverRunsAndTheLogNamesTheField(CapturedOutput output) throws Exception {
        assertThat(status("/guests", "{\"name\":\"\"}")).isEqualTo(400);

        verify(controller, never()).welcome(any());
        assertThat(output).contains("MethodArgumentNotValidException", "on field 'name'", "must not be blank");
    }

    /** "In depth": null, then "", then spaces, for the three rules. */
    @Test
    void theThreeRulesDrawTheLineInDifferentPlaces() throws Exception {
        String[] bodies = {"{}", "{\"name\":\"\"}", "{\"name\":\"   \"}"};
        assertThat(statuses("/not-null", bodies)).containsExactly(400, 200, 200);
        assertThat(statuses("/not-empty", bodies)).containsExactly(400, 400, 200);
        assertThat(statuses("/not-blank", bodies)).containsExactly(400, 400, 400);
    }

    /** "In depth": the rules are checked where Spring is asked to, not by Java. */
    @Test
    void newBuildsAGuestWithAnEmptyName() {
        assertThat(new Guest("").name()).isEmpty();
    }

    private Integer[] statuses(String path, String... bodies) throws Exception {
        var statuses = new Integer[bodies.length];
        for (int i = 0; i < bodies.length; i++) {
            statuses[i] = status(path, bodies[i]);
        }
        return statuses;
    }

    private int status(String path, String body) throws Exception {
        return Web.post(server, path, "application/json", body).statusCode();
    }
}
