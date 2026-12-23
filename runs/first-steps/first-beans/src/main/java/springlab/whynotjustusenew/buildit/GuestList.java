package springlab.whynotjustusenew.buildit;

import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class GuestList {

    List<String> names() {
        return List.of("Ada", "Grace");
    }
}
