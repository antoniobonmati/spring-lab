package springlab.signinwithsomebodyelse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import springlab.Recording;
import springlab.securityindepth.Pom;
import springlab.signinwithsomebodyelse.Both.Got;

/** Ana signs in to a shop with another server, signs out of the shop, and signs in again. */
class SignInWithSomebodyElseTest {

    record Run(List<Got> signIn, List<Got> signOut, List<Got> again, boolean askedAgain, String page) {}

    @Test
    void recordsSigningInOutAndInAgainWithBothWaysOfSigningOut() throws Exception {
        Map<String, Run> runs = new LinkedHashMap<>();
        runs.put("default", run());
        runs.put("everywhere", run(SignOutEverywhere.class));

        for (Run run : runs.values()) {
            assertThat(run.page()).isEqualTo("account of ana");
            // The password goes to the sign-in server, never to the shop.
            assertThat(run.signIn())
                    .filteredOn(got -> got.sent().contains("password"))
                    .extracting(Got::app, Got::request)
                    .containsExactly(tuple("sign-in server", "POST /login"));
            // The shop itself fetches the tokens, with the code the browser brought.
            assertThat(run.signIn())
                    .filteredOn(got -> got.from().equals("shop"))
                    .extracting(Got::request)
                    .contains("POST /oauth2/token");
            // No token comes through the browser while she signs in.
            assertThat(run.signIn())
                    .filteredOn(got -> got.from().equals("browser"))
                    .flatExtracting(Got::sent)
                    .doesNotContain("access_token", "id_token", "id_token_hint");
        }
        Run kept = runs.get("default");
        assertThat(kept.askedAgain()).isFalse();
        assertThat(kept.signOut()).allMatch(got -> got.app().equals("shop"));
        Run everywhere = runs.get("everywhere");
        assertThat(everywhere.askedAgain()).isTrue();
        assertThat(everywhere.signOut()).extracting(Got::request).contains("GET /connect/logout");
        // The second way does send one through it, to say who is leaving.
        assertThat(everywhere.signOut()).anyMatch(
                got -> got.from().equals("browser") && got.sent().contains("id_token_hint"));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("shop", Both.SHOP_YAML.strip());
        recording.put("server", Both.SERVER_YAML.strip());
        recording.put("clientDependency", Pom.dependency("spring-boot-starter-security-oauth2-client"));
        recording.put(
                "serverDependency", Pom.dependency("spring-boot-starter-security-oauth2-authorization-server"));
        recording.put("account", Recording.source(AccountController.class));
        recording.put("everywhere", Recording.source(SignOutEverywhere.class));
        recording.put("needsSecret", Recording.source(NeedsShopSecret.class));
        Recording.save("sign-in-with-somebody-else", recording);
    }

    private static Run run(Class<?>... shop) throws Exception {
        try (var both = new Both(shop)) {
            String page = both.open(both.shopAddress + "/account");
            List<Got> signIn = both.taken();
            both.signOut();
            List<Got> signOut = both.taken();
            assertThat(both.open(both.shopAddress + "/account")).isEqualTo(page);
            List<Got> again = both.taken();
            boolean asked = again.stream().anyMatch(got -> got.sent().contains("password"));
            return new Run(signIn, signOut, again, asked, page);
        }
    }
}
