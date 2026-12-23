package springlab.whynotjustusenew.asked.after;

import org.springframework.stereotype.Component;

@Component
public class Greeter {

    private final GuestList guestList;

    public Greeter(GuestList guestList) {
        this.guestList = guestList;
    }

    String greet() {
        return "Hello, " + String.join(" and ", guestList.names()) + "!";
    }

    String bye() {
        return "Bye, " + String.join(" and ", guestList.names()) + "!";
    }
}
