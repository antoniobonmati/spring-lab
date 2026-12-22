package springlab.howmanyobjects;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
public class FreshCartPanel {

    private final ObjectProvider<CartStore> carts;

    FreshCartPanel(ObjectProvider<CartStore> carts) {
        this.carts = carts;
    }

    int add(String item) {
        CartStore cart = carts.getObject();
        cart.add(item);
        return cart.number();
    }
}
