package springlab.wheresecretsdonotgo.app;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PaymentController {

    private final ShopSettings settings;

    PaymentController(ShopSettings settings) {
        this.settings = settings;
    }

    /** Says whether there is a key, never what it is. */
    @GetMapping("/payments")
    String payments() {
        if (settings.paymentKey().equals("change-me")) {
            return "Not ready: the key is still the placeholder";
        }
        return "Ready to take payments";
    }
}
