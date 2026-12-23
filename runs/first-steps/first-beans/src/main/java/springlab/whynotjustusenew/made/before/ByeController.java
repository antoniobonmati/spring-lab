package springlab.whynotjustusenew.made.before;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ByeController {

    private final Greeter greeter = new Greeter();

    @GetMapping("/bye")
    String bye() {
        return greeter.bye();
    }
}
