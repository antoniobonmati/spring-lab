package springlab.askforitintheconstructor.buildit;

import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class GuestList {

    public GuestList() {
        System.out.println("GuestList made");
    }

    List<String> names() {
        return List.of("Ada", "Grace");
    }
}
