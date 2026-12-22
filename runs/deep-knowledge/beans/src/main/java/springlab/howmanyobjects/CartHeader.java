package springlab.howmanyobjects;

import org.springframework.stereotype.Component;

@Component
public class CartHeader {

    private final CartStore cart;

    CartHeader(CartStore cart) {
        this.cart = cart;
    }

    int count() {
        return cart.count();
    }

    int storeNumber() {
        return cart.number();
    }
}
