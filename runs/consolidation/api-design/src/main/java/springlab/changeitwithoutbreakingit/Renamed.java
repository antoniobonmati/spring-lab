package springlab.changeitwithoutbreakingit;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class Renamed {

    @GetMapping("/products")
    List<ProductV2> products() {
        return List.of(new ProductV2(1, "Mug", 10), new ProductV2(2, "Teapot", 25));
    }
}
