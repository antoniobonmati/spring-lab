package springlab.whatrollsback;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrderController {

    private final Shop shop;

    OrderController(Shop shop) {
        this.shop = shop;
    }

    @PostMapping("/orders")
    void order(@RequestParam String product) throws Exception {
        shop.order(product);
    }
}
