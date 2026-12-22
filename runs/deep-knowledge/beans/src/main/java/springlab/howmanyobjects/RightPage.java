package springlab.howmanyobjects;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RightPage {

    private final VisitCounter counter;

    RightPage(VisitCounter counter) {
        this.counter = counter;
    }

    @GetMapping("/right")
    int visit() {
        return counter.next();
    }
}
