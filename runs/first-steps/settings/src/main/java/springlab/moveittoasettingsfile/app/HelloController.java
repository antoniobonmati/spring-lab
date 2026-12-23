package springlab.moveittoasettingsfile.app;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    private final String greeting;

    HelloController(@Value("${greeting}") String greeting) {
        this.greeting = greeting;
    }

    @GetMapping("/hello")
    String hello() {
        return greeting + "!";
    }
}
