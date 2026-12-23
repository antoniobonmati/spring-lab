package springlab.wheredoesspringlook.same.hello;

import org.springframework.stereotype.Component;

@Component
public class Greeter {

    public String greet() {
        return "Hello!";
    }
}
