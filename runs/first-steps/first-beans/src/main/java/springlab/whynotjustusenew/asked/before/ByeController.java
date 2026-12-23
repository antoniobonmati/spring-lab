package springlab.whynotjustusenew.asked.before;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ByeController {

    private final Greeter greeter;

    public ByeController(Greeter greeter) {
        this.greeter = greeter;
    }

    @GetMapping("/bye")
    String bye() {
        return greeter.bye();
    }
}
