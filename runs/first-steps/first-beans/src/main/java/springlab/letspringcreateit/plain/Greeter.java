package springlab.letspringcreateit.plain;

import java.util.List;

public class Greeter {

    public Greeter() {
        System.out.println("A Greeter was made");
    }

    String greet(List<String> guests) {
        return "Hello, " + String.join(" and ", guests) + "!";
    }
}
