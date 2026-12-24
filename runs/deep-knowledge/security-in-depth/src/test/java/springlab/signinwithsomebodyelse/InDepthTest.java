package springlab.signinwithsomebodyelse;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import springlab.securityindepth.Browser;

/** Proves what the lesson's "In depth" says. */
class InDepthTest {

    @RestController
    static class Who {

        @GetMapping("/who")
        String who(Authentication signedIn) {
            var user = (OidcUser) signedIn.getPrincipal();
            return user.getName() + " " + user.getSubject() + " " + signedIn.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .sorted()
                    .toList();
        }
    }

    @Test
    void theNameIsTheSubClaimAndNoRoleComesWithIt() throws Exception {
        try (var both = new Both(Who.class)) {
            String[] who = both.open(both.shopAddress + "/who").split(" ", 3);
            assertThat(who[0]).isEqualTo(who[1]);
            assertThat(who[2]).contains("SCOPE_openid").doesNotContain("ROLE_");
        }
    }

    @RestController
    static class Token {

        @GetMapping("/token")
        String token(@AuthenticationPrincipal OidcUser user) {
            return user.getIdToken().getTokenValue();
        }
    }

    @Test
    void theIdTokenPassesThroughTheBrowserAtSignOut() throws Exception {
        try (var both = new Both(SignOutEverywhere.class, Token.class)) {
            String idToken = both.open(both.shopAddress + "/token");
            assertThat(both.signOut())
                    .anyMatch(to -> to.getPath().equals("/connect/logout")
                            && to.getQuery().contains("id_token_hint=" + idToken));
        }
    }

    @Test
    void anAnswerThatTheShopDidNotAskForIsRefused() throws Exception {
        try (var both = new Both();
                var browser = new Browser()) {
            var response = browser.get(both.shopAddress + "/login/oauth2/code/sign-in?code=made-up&state=made-up");
            assertThat(response.statusCode()).isEqualTo(302);
            assertThat(response.headers().firstValue("Location")).hasValueSatisfying(
                    to -> assertThat(to).endsWith("/login?error"));
            assertThat(both.taken()).noneMatch(got -> got.app().equals("sign-in server"));
        }
    }
}
