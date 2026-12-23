package springlab.beansthatneedeachother.lazy;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrderController {

    private final OrderService orders;

    OrderController(OrderService orders) {
        this.orders = orders;
    }

    @GetMapping("/orders/{order}/invoice")
    String invoice(@PathVariable int order) {
        return orders.invoice(order);
    }
}
