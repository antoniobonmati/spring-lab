package springlab.signinwithasession;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import springlab.security.Browser;
import springlab.security.Client;

/** Proves what the lesson's "In depth" and "Why" say. */
class InDepthTest {

    @Test
    void theIdChangesAtSignInAndTheOldOneStaysSignedOut() throws Exception {
        try (var app = Shop.start(ShopApp.class)) {
            var browser = new Browser();
            browser.get(app, "/me");
            String before = browser.cookie("JSESSIONID");

            browser.signIn(app, "ana", Shop.PASSWORD);

            assertThat(before).isNotNull().isNotEqualTo(browser.cookie("JSESSIONID"));
            assertThat(Client.send(app, "GET", "/me", "Accept", "text/html",
                                    "Cookie", "JSESSIONID=" + before)
                            .statusCode())
                    .isEqualTo(302);
        }
    }

    @Test
    void aScriptInThePageCannotReadTheCookieAndAPropertyKeepsItToHttps() throws Exception {
        try (var app = Shop.start(ShopApp.class)) {
            assertThat(cookie(app)).contains("; HttpOnly").doesNotContain("Secure");
        }
        try (var app = Shop.start(ShopApp.class, "--server.servlet.session.cookie.secure=true")) {
            assertThat(cookie(app)).contains("; Secure");
        }
    }

    @Test
    void anIdleSessionLastsHalfAnHour() throws Exception {
        try (var app = Shop.start(ShopApp.class)) {
            new Browser().get(app, "/me");

            assertThat(app.getBean(Shop.Sessions.class).idleSeconds).isEqualTo(30 * 60);
        }
        try (var app = Shop.start(ShopApp.class, "--server.servlet.session.timeout=10m")) {
            new Browser().get(app, "/me");

            assertThat(app.getBean(Shop.Sessions.class).idleSeconds).isEqualTo(10 * 60);
        }
    }

    @Test
    void aPropertyCarriesSessionsOverARestart(@TempDir Path directory) throws Exception {
        String[] settings = {
            "--server.servlet.session.persistent=true",
            "--server.servlet.session.store-dir=" + directory
        };
        var browser = new Browser();
        try (var app = Shop.start(ShopApp.class, settings)) {
            browser.signIn(app, "ana", Shop.PASSWORD);
        }
        try (var app = Shop.start(ShopApp.class, settings)) {
            assertThat(browser.get(app, "/me").statusCode()).isEqualTo(200);
        }
    }

    @Test
    void aSignInWithoutTheFormsTokenIsRefused() throws Exception {
        try (var app = Shop.start(ShopApp.class)) {
            var response = Client.send(app, "POST",
                    "/login?username=ana&password=" + Shop.PASSWORD);

            // The right password, and still no way in: it is sent back to the sign-in page.
            assertThat(Shop.to(response)).isEqualTo("/login");
            String cookie = response.headers().firstValue("Set-Cookie").orElse("");
            assertThat(Client.send(app, "GET", "/me", "Cookie", cookie.split(";")[0]).statusCode())
                    .isEqualTo(302);
        }
    }

    private static String cookie(org.springframework.context.ConfigurableApplicationContext app)
            throws Exception {
        return Client.send(app, "GET", "/me", "Accept", "text/html")
                .headers()
                .firstValue("Set-Cookie")
                .orElseThrow();
    }
}
