package springlab.twobeansofonetype.gateway;

import springlab.twobeansofonetype.Checkout;
import springlab.twobeansofonetype.PaymentGateway;

public class PlainCheckout implements Checkout {

    private final PaymentGateway gateway;

    PlainCheckout(PaymentGateway gateway) {
        this.gateway = gateway;
    }

    @Override
    public PaymentGateway gateway() {
        return gateway;
    }
}
