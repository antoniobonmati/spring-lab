package springlab.oneclassonejob.split;

import java.util.List;

public class Greeter {

    String greet(List<String> guests) {
        return "Hello, " + String.join(" and ", guests) + "!";
    }
}
