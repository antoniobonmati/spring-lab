package springlab.signinwithsomebodyelse;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AccountController {

    @GetMapping("/account")
    String account(@AuthenticationPrincipal OidcUser user) {
        return "account of " + user.getName(); // the sub claim of the sign-in server's token
    }
}
