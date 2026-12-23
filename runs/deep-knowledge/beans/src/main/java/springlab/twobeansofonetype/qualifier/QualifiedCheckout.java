package springlab.twobeansofonetype.qualifier;

import org.springframework.beans.factory.annotation.Qualifier;
import springlab.twobeansofonetype.Checkout;
import springlab.twobeansofonetype.PaymentGateway;

public class QualifiedCheckout implements Checkout {

    private final PaymentGateway gateway;

    QualifiedCheckout(@Qualifier("stripe") PaymentGateway gateway) {
        this.gateway = gateway;
    }

    @Override
    public PaymentGateway gateway() {
        return gateway;
    }
}
