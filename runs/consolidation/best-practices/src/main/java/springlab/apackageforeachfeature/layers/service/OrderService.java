package springlab.apackageforeachfeature.layers.service;

import springlab.apackageforeachfeature.layers.model.Order;
import springlab.apackageforeachfeature.layers.repository.OrderRepository;
import org.springframework.stereotype.Service;

@Service
public class OrderService {

    private final OrderRepository orders;

    public OrderService(OrderRepository orders) {
        this.orders = orders;
    }

    /** What is to be paid: a cancelled order is not. */
    public int total() {
        return orders.findAll().stream()
                .filter(order -> !order.cancelled())
                .mapToInt(Order::euros)
                .sum();
    }
}
