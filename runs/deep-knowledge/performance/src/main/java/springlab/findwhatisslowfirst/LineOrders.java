package springlab.findwhatisslowfirst;

import io.micrometer.observation.annotation.Observed;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LineOrders implements Orders {

    public record Line(int id, String item, String customerName) {}

    private final PurchaseOrderRepository repository;

    LineOrders(PurchaseOrderRepository repository) {
        this.repository = repository;
    }

    @Observed(name = "orders.list") // a timer on the suspect
    @Transactional(readOnly = true)
    @Override
    public List<Line> list() {
        return repository.findAll().stream()
                .map(order -> new Line(order.getId(), order.getItem(), order.getCustomerName()))
                .toList();
    }
}
