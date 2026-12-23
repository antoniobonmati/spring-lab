package springlab.whoownstherelation;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AddBoth implements LineAdder {

    private final OrderRepository orders;

    AddBoth(OrderRepository orders) {
        this.orders = orders;
    }

    @Override
    @Transactional
    public int add(long orderId, String product) {
        Order order = orders.findById(orderId).orElseThrow();
        order.addLine(new OrderLine(product));
        return order.getLines().size();
    }
}
