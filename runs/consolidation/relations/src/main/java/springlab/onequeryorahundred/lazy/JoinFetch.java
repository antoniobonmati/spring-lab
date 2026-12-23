package springlab.onequeryorahundred.lazy;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import springlab.onequeryorahundred.OrderList;
import springlab.onequeryorahundred.OrderRow;

@Service
public class JoinFetch implements OrderList {

    private final OrderRepository orders;

    JoinFetch(OrderRepository orders) {
        this.orders = orders;
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderRow> rows() {
        return orders.findAllWithCustomer()
                .stream()
                .map(order -> new OrderRow(
                        order.getId(),
                        order.getCustomer().getName()))
                .toList();
    }
}
