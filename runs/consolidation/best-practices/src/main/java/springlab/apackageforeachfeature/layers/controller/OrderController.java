package springlab.apackageforeachfeature.layers.controller;

import springlab.apackageforeachfeature.layers.service.OrderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrderController {

    private final OrderService orders;

    public OrderController(OrderService orders) {
        this.orders = orders;
    }

    @GetMapping("/orders/total")
    public int total() {
        return orders.total();
    }
}
