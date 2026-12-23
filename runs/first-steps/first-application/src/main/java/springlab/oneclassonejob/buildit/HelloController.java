package springlab.oneclassonejob.buildit;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    private final GuestList guestList = new GuestList();
    private final Greeter greeter = new Greeter();

    @GetMapping("/hello")
    String hello() {
        return greeter.greet(guestList.names());
    }
}
