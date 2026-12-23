package springlab.letspringcreateit.component;

import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class Greeter {

    public Greeter() {
        System.out.println("A Greeter was made");
    }

    String greet(List<String> guests) {
        return "Hello, " + String.join(" and ", guests) + "!";
    }
}
