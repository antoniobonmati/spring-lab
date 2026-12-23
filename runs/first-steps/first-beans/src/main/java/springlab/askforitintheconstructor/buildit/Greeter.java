package springlab.askforitintheconstructor.buildit;

import org.springframework.stereotype.Component;

@Component
public class Greeter {

    private final GuestList guestList;

    public Greeter(GuestList guestList) {
        this.guestList = guestList;
        System.out.println("Greeter made");
    }

    String greet() {
        return "Hello, " + String.join(" and ", guestList.names()) + "!";
    }
}
