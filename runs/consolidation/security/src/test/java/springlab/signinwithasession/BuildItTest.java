package springlab.signinwithasession;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import springlab.security.Browser;
import springlab.security.Client;
import springlab.signinwithasession.buildit.BookApp;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    @Test
    void visitsAreCountedUntilYouSignOut() throws Exception {
        try (var app = Client.startWithVariables(
                BookApp.class, Map.of("SPRING_SECURITY_USER_PASSWORD", Shop.PASSWORD))) {
            var browser = new Browser();
            browser.signIn(app, "user", Shop.PASSWORD);

            assertThat(browser.get(app, "/visits").body()).isEqualTo("Visit 1");
            assertThat(browser.get(app, "/visits").body()).isEqualTo("Visit 2");
            browser.submit(app, "/logout", Map.of());
            assertThat(browser.get(app, "/visits").statusCode()).isEqualTo(302);
            browser.signIn(app, "user", Shop.PASSWORD);
            assertThat(browser.get(app, "/visits").body()).isEqualTo("Visit 1");
        }
    }
}
