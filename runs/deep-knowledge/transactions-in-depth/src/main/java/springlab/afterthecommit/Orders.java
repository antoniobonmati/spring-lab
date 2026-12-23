package springlab.afterthecommit;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Orders {

    private final PurchaseRepository purchases;
    private final ApplicationEventPublisher events;

    Orders(PurchaseRepository purchases, ApplicationEventPublisher events) {
        this.purchases = purchases;
        this.events = events;
    }

    @Transactional
    public void place(String item) {
        purchases.save(new Purchase(item));
        events.publishEvent(new OrderPlaced(item));
    }
}
