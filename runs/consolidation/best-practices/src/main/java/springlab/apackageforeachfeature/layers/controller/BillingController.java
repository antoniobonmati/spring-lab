package springlab.apackageforeachfeature.layers.controller;

import springlab.apackageforeachfeature.layers.model.Order;
import springlab.apackageforeachfeature.layers.repository.OrderRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BillingController {

    private final OrderRepository orders;

    public BillingController(OrderRepository orders) {
        this.orders = orders;
    }

    /** Straight to the data: nobody said it could not. */
    @GetMapping("/bill")
    int bill() {
        return orders.findAll().stream().mapToInt(Order::euros).sum();
    }
}
