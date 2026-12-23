package springlab.onequeryorahundred;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrderController {

    private final OrderList orders;

    OrderController(OrderList orders) {
        this.orders = orders;
    }

    @GetMapping("/orders")
    List<OrderRow> orders() {
        return orders.rows();
    }
}
