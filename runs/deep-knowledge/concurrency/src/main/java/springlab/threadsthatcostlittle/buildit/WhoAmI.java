package springlab.threadsthatcostlittle.buildit;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class WhoAmI {

    @GetMapping("/thread")
    String thread() {
        return Thread.currentThread().toString();
    }
}
