package springlab.twobeansofonetype.stripe;

import springlab.twobeansofonetype.Checkout;
import springlab.twobeansofonetype.PaymentGateway;

public class NamedCheckout implements Checkout {

    private final PaymentGateway gateway;

    NamedCheckout(PaymentGateway stripe) {
        this.gateway = stripe;
    }

    @Override
    public PaymentGateway gateway() {
        return gateway;
    }
}
