package springlab.passwordsyoucannotreadback;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.security.core.userdetails.UserDetailsService;
import springlab.passwordsyoucannotreadback.buildit.BookApp;
import springlab.security.Client;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void thePasswordGivenAtStartupSignsInAndIsKeptHashed() throws Exception {
        String password = UUID.randomUUID().toString();
        try (var app = new SpringApplicationBuilder(BookApp.class)
                .run("--server.address=127.0.0.1", "--server.port=0",
                        "--app.password=" + password)) {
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
