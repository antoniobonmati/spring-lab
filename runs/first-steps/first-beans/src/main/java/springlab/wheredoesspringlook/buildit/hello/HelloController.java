package springlab.wheredoesspringlook.buildit.hello;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import springlab.wheredoesspringlook.buildit.hello.words.Greeter;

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
