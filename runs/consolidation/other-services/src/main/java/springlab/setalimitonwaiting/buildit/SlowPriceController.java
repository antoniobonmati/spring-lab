package springlab.setalimitonwaiting.buildit;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Stands for a server that is having a bad day. */
@RestController
public class SlowPriceController {

    @GetMapping("/slow-price")
    int price() throws InterruptedException {
        Thread.sleep(5000);
        return 12;
    }
}
