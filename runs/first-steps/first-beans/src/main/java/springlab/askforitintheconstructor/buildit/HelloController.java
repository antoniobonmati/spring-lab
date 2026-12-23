package springlab.askforitintheconstructor.buildit;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    private final Greeter greeter;
    private final Farewell farewell;

    public HelloController(Greeter greeter, Farewell farewell) {
        this.greeter = greeter;
        this.farewell = farewell;
    }

    @GetMapping("/hello")
    String hello() {
        return greeter.greet();
    }

    @GetMapping("/bye")
    String bye() {
        return farewell.say();
    }
}
