package springlab.findwhatisslowfirst;

import io.micrometer.observation.annotation.Observed;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EntityOrders implements Orders {

    private final PurchaseOrderRepository repository;

    EntityOrders(PurchaseOrderRepository repository) {
        this.repository = repository;
    }

    @Observed(name = "orders.list") // a timer on the suspect
    @Transactional(readOnly = true)
    @Override
    public List<PurchaseOrder> list() {
        return repository.findAll();
    }
}
