package springlab.loadedtoolate.buildit;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OwnerCheck {

    private final EntityManager entities;

    OwnerCheck(EntityManager entities) {
        this.entities = entities;
    }

    @Transactional(readOnly = true)
    public String bothWays(long orderId, Customer signedIn) {
        Customer owner = ownerOf(orderId);
        return signedIn.equals(owner) + " " + owner.equals(signedIn);
    }

    @Transactional(readOnly = true)
    public Customer ownerOf(long orderId) {
        return entities.find(PurchaseOrder.class, orderId).getCustomer();
    }
}
