package springlab.whoownstherelation;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AddToList implements LineAdder {

    private final OrderRepository orders;

    AddToList(OrderRepository orders) {
        this.orders = orders;
    }

    @Override
    @Transactional
    public int add(long orderId, String product) {
        Order order = orders.findById(orderId).orElseThrow();
        order.getLines().add(new OrderLine(product));
        return order.getLines().size();
    }
}
