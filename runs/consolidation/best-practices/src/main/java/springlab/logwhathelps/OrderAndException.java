package springlab.logwhathelps;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class OrderAndException {

    private static final Logger log = LoggerFactory.getLogger(OrderAndException.class);
    private final Checkout checkout;

    public OrderAndException(Checkout checkout) {
        this.checkout = checkout;
    }

    @PostMapping("/orders/{order}/pay")
    void pay(@PathVariable int order) {
        try {
            checkout.pay(order);
        } catch (PaymentFailed failure) {
            log.error("Payment of order {} failed", order, failure);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
        }
    }
}
