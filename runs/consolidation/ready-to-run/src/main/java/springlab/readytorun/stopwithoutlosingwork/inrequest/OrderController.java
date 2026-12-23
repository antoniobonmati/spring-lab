package springlab.readytorun.stopwithoutlosingwork.inrequest;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import springlab.readytorun.stopwithoutlosingwork.Receipts;

@RestController
public class OrderController {

    private final Receipts receipts;

    OrderController(Receipts receipts) {
        this.receipts = receipts;
    }

    @PostMapping("/orders")
    void order(@RequestBody String order) {
        receipts.write(order);
    }
}
