package springlab.whycsrfexists;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import springlab.securityindepth.Browser;
import springlab.whycsrfexists.buildit.App;
import springlab.whycsrfexists.buildit.TransferPage;

/** Proves that the "Now build it" solution does what "You are done when" says. */
class BuildItTest {

    private static final Pattern FIELD = Pattern.compile("name=\"_csrf\" value=\"([^\"]*)\"");

    @Test
    void theApplicationsOwnFormWorksAndTheOtherPagesDoesNot() throws Exception {
        String password = UUID.randomUUID().toString();
        try (var app = new SpringApplicationBuilder(App.class, TransferPage.class)
                        .run("--server.address=127.0.0.1", "--server.port=0",
                                "--spring.security.user.password=" + password);
                var browser = new Browser()) {
            String transfer = "http://127.0.0.1:" + app.getEnvironment().getProperty("local.server.port")
                    + "/transfer";
            String login = transfer.replace("/transfer", "/login");
            browser.submit(browser.get(login), "&username=user&password=" + Browser.encode(password));

            var forged = browser.post(transfer, "amount=50&to=mallory"); // the fields of evil.html
            assertThat(forged.statusCode()).isEqualTo(403);
            assertThat(forged.body()).doesNotContain("sent");

            var field = FIELD.matcher(browser.get(transfer).body());
            assertThat(field.find()).isTrue();
            var own = browser.post(transfer, "amount=5&to=ben&_csrf=" + Browser.encode(field.group(1)));
            assertThat(own.body()).isEqualTo("sent 5 to ben");
        }
    }
}
