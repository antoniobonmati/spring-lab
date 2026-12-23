package springlab.wheredoesspringlook.inside.hello.words;

import org.springframework.stereotype.Component;

@Component
public class Greeter {

    public String greet() {
        return "Hello!";
    }
}
