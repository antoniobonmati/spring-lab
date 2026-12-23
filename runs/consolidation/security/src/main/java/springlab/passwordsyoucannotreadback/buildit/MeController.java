package springlab.passwordsyoucannotreadback.buildit;

import java.security.Principal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MeController {

    @GetMapping("/me")
    String me(Principal user) {
        return user.getName();
    }
}
