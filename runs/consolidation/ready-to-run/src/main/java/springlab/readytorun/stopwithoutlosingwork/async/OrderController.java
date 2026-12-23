package springlab.readytorun.stopwithoutlosingwork.async;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@RestController
public class OrderController {

    private final BackgroundReceipts receipts;

    OrderController(BackgroundReceipts receipts) {
        this.receipts = receipts;
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void order(@RequestBody String order) {
        receipts.write(order);
    }
}
