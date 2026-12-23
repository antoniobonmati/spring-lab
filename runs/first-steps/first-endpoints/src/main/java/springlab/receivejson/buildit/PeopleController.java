package springlab.receivejson.buildit;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PeopleController {

    @PostMapping("/people")
    String greet(@RequestBody Person person) {
        return "Hello, " + person.name() + ", age " + person.age();
    }
}
