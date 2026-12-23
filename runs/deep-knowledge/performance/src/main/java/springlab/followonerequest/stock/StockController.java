package springlab.followonerequest.stock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StockController {

    private static final Logger log = LoggerFactory.getLogger(StockController.class);

    @GetMapping("/stock")
    public int stock() {
        log.info("stock asked");
        return 3;
    }
}
