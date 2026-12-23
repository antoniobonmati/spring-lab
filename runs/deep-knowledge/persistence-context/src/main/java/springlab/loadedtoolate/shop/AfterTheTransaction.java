package springlab.loadedtoolate.shop;

import org.springframework.stereotype.Component;

/** No transaction here: ownerOf() has ended its own before the comparison. */
@Component
public class AfterTheTransaction {

    private final InTheTransaction orders;

    AfterTheTransaction(InTheTransaction orders) {
        this.orders = orders;
    }

    public boolean signedInEquals(long orderId, Customer signedIn) {
        return signedIn.equals(orders.ownerOf(orderId));
    }

    public boolean ownerEquals(long orderId, Customer signedIn) {
        return orders.ownerOf(orderId).equals(signedIn);
    }
}
