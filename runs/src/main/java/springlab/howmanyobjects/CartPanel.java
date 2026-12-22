package springlab.howmanyobjects;

import org.springframework.stereotype.Component;

@Component
public class CartPanel {

    private final CartStore cart;

    CartPanel(CartStore cart) {
        this.cart = cart;
    }

    int add(String item) {
        cart.add(item);
        return cart.number();
    }
}
