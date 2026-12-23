package springlab.findwhatisslowfirst;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrderController {

    private final Orders orders;

    OrderController(Orders orders) {
        this.orders = orders;
    }

    @GetMapping("/orders")
    public List<?> orders() {
        return orders.list(); // turned into JSON after this method returns
    }
}
