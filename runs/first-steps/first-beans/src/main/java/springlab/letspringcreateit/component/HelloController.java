package springlab.letspringcreateit.component;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    private final Greeter greeter = new Greeter();

    @GetMapping("/hello")
    String hello() {
        return greeter.greet(List.of("Ada", "Grace"));
    }
}
