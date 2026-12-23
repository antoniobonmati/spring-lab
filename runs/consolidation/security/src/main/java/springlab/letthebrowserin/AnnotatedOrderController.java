package springlab.letthebrowserin;

import java.util.List;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@CrossOrigin("https://shop.example")
public class AnnotatedOrderController {

    @GetMapping("/orders")
    List<String> orders() {
        return List.of("Mug");
    }
}
