package springlab.groupsettingsinarecord.checked;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ShopController {

    private final ShopSettings settings;

    ShopController(ShopSettings settings) {
        this.settings = settings;
    }

    @GetMapping("/shop")
    String shop() {
        return settings.name() + " lends up to " + settings.maxBooks() + " books";
    }
}
