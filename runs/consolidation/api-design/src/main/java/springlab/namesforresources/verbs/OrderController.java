package springlab.namesforresources.verbs;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import springlab.namesforresources.Orders;

@RestController
public class OrderController {

    private final Orders orders;

    OrderController(Orders orders) {
        this.orders = orders;
    }

    @RequestMapping("/getOrder")
    Orders.Order get(@RequestParam long id) {
        return orders.get(id);
    }

    @RequestMapping("/deleteOrder")
    void delete(@RequestParam long id) {
        orders.delete(id);
    }
}
