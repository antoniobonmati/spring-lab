package springlab.askforitintheconstructor.buildit;

import org.springframework.stereotype.Component;

@Component
public class Farewell {

    private final GuestList guestList;

    public Farewell(GuestList guestList) {
        this.guestList = guestList;
    }

    String say() {
        return "Bye, " + String.join(" and ", guestList.names()) + "!";
    }
}
