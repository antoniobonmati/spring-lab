package springlab.wheredoesspringlook.inside.hello;

import springlab.wheredoesspringlook.inside.hello.words.Greeter;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    private final Greeter greeter;

    public HelloController(Greeter greeter) {
        this.greeter = greeter;
    }

    @GetMapping("/hello")
    String hello() {
        return greeter.greet();
    }
}
