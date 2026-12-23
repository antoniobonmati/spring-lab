package springlab.thefilterchainstepbystep.buildit;

import java.security.Principal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AccountController {

    @GetMapping("/account")
    String account(Principal user) {
        return "account of " + user.getName();
    }

    @GetMapping("/api/orders")
    String orders(Principal user) {
        return "orders of " + user.getName();
    }
}
