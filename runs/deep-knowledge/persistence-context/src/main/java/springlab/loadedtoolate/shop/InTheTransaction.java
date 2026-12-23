package springlab.loadedtoolate.shop;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InTheTransaction {

    private final PurchaseOrderRepository orders;

    InTheTransaction(PurchaseOrderRepository orders) {
        this.orders = orders;
    }

    @Transactional(readOnly = true)
    public boolean signedInEquals(long orderId, Customer signedIn) {
        Customer owner = ownerOf(orderId);
        return signedIn.equals(owner);
    }

    @Transactional(readOnly = true)
    public boolean ownerEquals(long orderId, Customer signedIn) {
        Customer owner = ownerOf(orderId);
        return owner.equals(signedIn);
    }

    @Transactional(readOnly = true)
    public Customer ownerOf(long orderId) {
        return orders.findById(orderId).orElseThrow().getCustomer();
    }
}
