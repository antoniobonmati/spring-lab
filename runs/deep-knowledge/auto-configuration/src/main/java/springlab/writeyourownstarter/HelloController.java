package springlab.writeyourownstarter;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import springlab.greeting.Greeter;

@RestController
public class HelloController {

    private final Greeter greeter;

    HelloController(Greeter greeter) {
        this.greeter = greeter;
    }

    @GetMapping("/hello")
    String hello() {
        return greeter.greet();
    }
}
