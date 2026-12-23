package springlab.readytorun.stopwithoutlosingwork.sharedpool;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;
import java.util.concurrent.CompletableFuture;
import springlab.readytorun.stopwithoutlosingwork.Receipts;

@RestController
public class OrderController {

    private final Receipts receipts;

    OrderController(Receipts receipts) {
        this.receipts = receipts;
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void order(@RequestBody String order) {
        CompletableFuture.runAsync(() -> receipts.write(order));
    }
}
