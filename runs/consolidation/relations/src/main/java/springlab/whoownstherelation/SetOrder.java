package springlab.whoownstherelation;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SetOrder implements LineAdder {

    private final OrderRepository orders;
    private final OrderLineRepository lines;

    SetOrder(OrderRepository orders, OrderLineRepository lines) {
        this.orders = orders;
        this.lines = lines;
    }

    @Override
    @Transactional
    public int add(long orderId, String product) {
        Order order = orders.findById(orderId).orElseThrow();
        OrderLine line = new OrderLine(product);
        line.setOrder(order);
        lines.save(line);
        return order.getLines().size();
    }
}
