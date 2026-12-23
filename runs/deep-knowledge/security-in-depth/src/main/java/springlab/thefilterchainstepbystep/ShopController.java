package springlab.thefilterchainstepbystep;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ShopController {

    @GetMapping("/products")
    String products() {
        return "tea";
    }

    @GetMapping("/orders")
    String orders() {
        return "order 7";
    }
}
