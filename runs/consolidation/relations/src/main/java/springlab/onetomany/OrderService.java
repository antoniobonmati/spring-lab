package springlab.onetomany;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final OrderRepository orders;

    OrderService(OrderRepository orders) {
        this.orders = orders;
    }

    public Order find(long id) {
        return orders.findById(id).orElseThrow();
    }

    @Transactional(readOnly = true)
    public int countLines(long id) {
        Order order = find(id);
        return order.getLines().size();
    }
}
