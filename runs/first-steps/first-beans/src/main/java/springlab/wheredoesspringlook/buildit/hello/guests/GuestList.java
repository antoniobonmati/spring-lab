package springlab.wheredoesspringlook.buildit.hello.guests;

import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class GuestList {

    public List<String> names() {
        return List.of("Ada", "Grace");
    }
}
