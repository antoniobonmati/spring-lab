package springlab.whynotjustusenew.asked.before;

import org.springframework.stereotype.Component;

@Component
public class Greeter {

    String greet() {
        return "Hello, Ada and Grace!";
    }

    String bye() {
        return "Bye, Ada and Grace!";
    }
}
