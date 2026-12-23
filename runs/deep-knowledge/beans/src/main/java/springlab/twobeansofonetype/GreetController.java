package springlab.twobeansofonetype;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GreetController {

    private final Greeter greeter;

    GreetController(@Qualifier("spanish") Greeter spanish) {
        this.greeter = spanish;
    }

    @GetMapping("/greet")
    String greet() {
        return greeter.greet();
    }
}
