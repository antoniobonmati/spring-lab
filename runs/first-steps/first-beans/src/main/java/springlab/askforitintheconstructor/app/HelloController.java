package springlab.askforitintheconstructor.app;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    private final Greeter greeter;

    public HelloController(Greeter greeter) {
        this.greeter = greeter;
        System.out.println("HelloController made");
    }

    @GetMapping("/hello")
    String hello() {
        return greeter.greet();
    }
}
