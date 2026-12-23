package springlab.createandrunyourfirstapplication.buildit;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    @GetMapping("/hello")
    String hello() {
        return "Hello!";
    }

    @GetMapping("/bye")
    String bye() {
        return "Bye!";
    }
}
