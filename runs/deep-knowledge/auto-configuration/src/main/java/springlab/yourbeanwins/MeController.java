package springlab.yourbeanwins;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MeController {

    @GetMapping("/me")
    Person me() {
        return new Person("Ana", null);
    }
}
