package springlab.oneclassonejob.together;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    @GetMapping("/hello")
    String hello() {
        var guests = List.of("Ada", "Grace");
        return "Hello, " + String.join(" and ", guests) + "!";
    }
}
