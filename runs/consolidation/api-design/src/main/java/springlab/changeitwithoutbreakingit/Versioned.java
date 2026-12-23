package springlab.changeitwithoutbreakingit;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/products")
public class Versioned {

    @GetMapping(version = "1")
    List<ProductV1> oldProducts() {
        return List.of(new ProductV1(1, "Mug", 10), new ProductV1(2, "Teapot", 25));
    }

    @GetMapping(version = "2")
    List<ProductV2> products() {
        return List.of(new ProductV2(1, "Mug", 10), new ProductV2(2, "Teapot", 25));
    }
}
