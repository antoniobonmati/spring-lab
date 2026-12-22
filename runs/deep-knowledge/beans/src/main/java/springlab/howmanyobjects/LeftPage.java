package springlab.howmanyobjects;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LeftPage {

    private final VisitCounter counter;

    LeftPage(VisitCounter counter) {
        this.counter = counter;
    }

    @GetMapping("/left")
    int visit() {
        return counter.next();
    }
}
