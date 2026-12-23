package springlab.wheredoesspringlook.buildit.hello.words;

import org.springframework.stereotype.Component;
import springlab.wheredoesspringlook.buildit.hello.guests.GuestList;

@Component
public class Greeter {

    private final GuestList guestList;

    public Greeter(GuestList guestList) {
        this.guestList = guestList;
    }

    public String greet() {
        return "Hello, " + String.join(" and ", guestList.names()) + "!";
    }
}
