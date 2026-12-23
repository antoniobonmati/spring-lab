package springlab.followonerequest.shop;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OfferController {

    private static final Logger log = LoggerFactory.getLogger(OfferController.class);

    private final Stock stock;

    OfferController(Stock stock) {
        this.stock = stock;
    }

    @GetMapping("/offer")
    public int offer() {
        log.info("offer asked");
        return stock.count();
    }
}
