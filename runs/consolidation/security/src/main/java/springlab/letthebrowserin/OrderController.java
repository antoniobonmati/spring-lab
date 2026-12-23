package springlab.letthebrowserin;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrderController {

    @GetMapping("/orders")
    List<String> orders() {
        return List.of("Mug");
    }
}
