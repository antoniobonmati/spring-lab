package springlab.signinwithasession;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.Recording;
import springlab.security.Browser;

/** Ana signs in, something happens, and she asks who she is again. Records each step. */
class SignInWithASessionTest {

    /** One answer of GET /me or of a form: the status, then the name or where it redirects. */
    record Answer(int status, String body, String to) {}

    /** The sessions the application holds before and after what happens in between. */
    record Run(Answer before, Answer signIn, Answer signedIn, int held, int heldAfter,
            Answer after) {}

    @Test
    void recordsWhatTheSameCookieGetsLater() throws Exception {
        var cookie = new String[1];
        Run nothing = run(Then.NOTHING, cookie);
        Run signOut = run(Then.SIGN_OUT, cookie);
        Run restart = run(Then.RESTART, cookie);

        var signInPage = new Answer(302, null, "/login");
        var ana = new Answer(200, "ana", null);
        for (Run run : new Run[] {nothing, signOut, restart}) {
            assertThat(run.before()).isEqualTo(signInPage);
            assertThat(run.signIn()).isEqualTo(new Answer(302, null, "/me?continue"));
            assertThat(run.signedIn()).isEqualTo(ana);
            assertThat(run.held()).isEqualTo(1);
        }
        assertThat(nothing.after()).isEqualTo(ana);
        assertThat(nothing.heldAfter()).isEqualTo(1);
        assertThat(signOut.after()).isEqualTo(signInPage);
        assertThat(signOut.heldAfter()).isZero();
        assertThat(restart.after()).isEqualTo(signInPage);
        assertThat(restart.heldAfter()).isZero();

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("nothing", nothing);
        runs.put("signOut", signOut);
        runs.put("restart", restart);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("cookie", cookie[0]);
        recording.put("runs", runs);
        recording.put("rules", Recording.source(SessionRules.class));
        recording.put("me", Recording.source(MeController.class));
        recording.put("visits",
                Recording.source(springlab.signinwithasession.buildit.VisitsController.class));
        Recording.save("sign-in-with-a-session", recording);
    }

    private enum Then {
        NOTHING,
        SIGN_OUT,
        RESTART
    }

    private static Run run(Then then, String[] cookie) throws Exception {
        var browser = new Browser();
        var app = Shop.start(ShopApp.class);
        try {
            Answer before = answer(browser.get(app, "/me"));
            var signIn = browser.signIn(app, "ana", Shop.PASSWORD);
            // The id is random: only its shape is recorded.
            cookie[0] = signIn.headers()
                    .firstValue("Set-Cookie")
                    .orElseThrow()
                    .replaceFirst("(?<=^JSESSIONID=)[0-9A-F]{32}(?=;)", "‹32 random characters›");
            Answer signedIn = answer(browser.get(app, "/me"));
            int held = held(app);

            if (then == Then.SIGN_OUT) {
                browser.submit(app, "/logout", Map.of());
            } else if (then == Then.RESTART) {
                app.close();
                app = Shop.start(ShopApp.class);
            }
            int heldAfter = held(app);
            return new Run(before, answer(signIn), signedIn, held, heldAfter,
                    answer(browser.get(app, "/me")));
        } finally {
            app.close();
        }
    }

    private static int held(ConfigurableApplicationContext app) {
        return app.getBean(Shop.Sessions.class).held.get();
    }

    private static Answer answer(HttpResponse<String> response) {
        return new Answer(
                response.statusCode(),
                response.statusCode() == 200 ? response.body() : null,
                Shop.to(response));
    }
}
