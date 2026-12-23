package springlab.whynotjustusenew.buildit;

import org.springframework.stereotype.Component;

@Component
public class Greeter {

    private final GuestList guestList;
    private final Punctuation punctuation;

    public Greeter(GuestList guestList, Punctuation punctuation) {
        this.guestList = guestList;
        this.punctuation = punctuation;
    }

    String greet() {
        return "Hello, " + String.join(" and ", guestList.names()) + punctuation.mark();
    }
}
