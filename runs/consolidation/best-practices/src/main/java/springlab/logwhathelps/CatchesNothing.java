package springlab.logwhathelps;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CatchesNothing {

    private final Checkout checkout;

    public CatchesNothing(Checkout checkout) {
        this.checkout = checkout;
    }

    @PostMapping("/orders/{order}/pay")
    void pay(@PathVariable int order) {
        checkout.pay(order);
    }
}
