package springlab.passwordsyoucannotreadback;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetailsService;
import springlab.passwordsyoucannotreadback.buildit.BookApp;
import springlab.security.Client;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void thePasswordGivenAtStartupSignsInAndIsKeptHashed() throws Exception {
        String password = UUID.randomUUID().toString();
        try (var app = Client.startWithVariables(BookApp.class, Map.of("APP_PASSWORD", password))) {
            var right = Client.send(
                    app, "GET", "/me", "Authorization", Client.basic("ana", password));
            assertThat(right.statusCode()).isEqualTo(200);
            assertThat(right.body()).isEqualTo("ana");
            assertThat(Client.send(
                                    app, "GET", "/me", "Authorization",
                                    Client.basic("ana", password + "x"))
                            .statusCode())
                    .isEqualTo(401);
            assertThat(app.getBean(UserDetailsService.class)
                            .loadUserByUsername("ana")
                            .getPassword())
                    .startsWith("{bcrypt}");
        }
    }
}
