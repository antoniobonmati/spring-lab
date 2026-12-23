package springlab.apackageforeachfeature.closed.billing;

import springlab.apackageforeachfeature.closed.orders.OrderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BillingController {

    private final OrderService orders;

    public BillingController(OrderService orders) {
        this.orders = orders;
    }

    @GetMapping("/bill")
    int bill() {
        return orders.total();
    }
}
