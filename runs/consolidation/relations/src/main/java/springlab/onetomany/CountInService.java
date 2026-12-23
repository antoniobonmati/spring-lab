package springlab.onetomany;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CountInService {

    private final OrderService orders;

    CountInService(OrderService orders) {
        this.orders = orders;
    }

    @GetMapping("/orders/{id}/line-count")
    int lineCount(@PathVariable long id) {
        return orders.countLines(id);
    }
}
