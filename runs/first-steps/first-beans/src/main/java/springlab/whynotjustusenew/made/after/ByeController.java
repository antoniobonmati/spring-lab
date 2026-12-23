package springlab.whynotjustusenew.made.after;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ByeController {

    private final Greeter greeter = new Greeter(new GuestList());

    @GetMapping("/bye")
    String bye() {
        return greeter.bye();
    }
}
