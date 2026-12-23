package springlab.tryagaincarefully;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PayController {

    private final Payments payments;

    public PayController(Payments payments) {
        this.payments = payments;
    }

    @PostMapping("/orders/{order}/pay")
    void pay(@PathVariable long order) {
        payments.pay(order);
    }
}
