package springlab.onetomany;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CountInController {

    private final OrderService orders;

    CountInController(OrderService orders) {
        this.orders = orders;
    }

    @GetMapping("/orders/{id}/line-count")
    int lineCount(@PathVariable long id) {
        Order order = orders.find(id);
        return order.getLines().size();
    }
}
