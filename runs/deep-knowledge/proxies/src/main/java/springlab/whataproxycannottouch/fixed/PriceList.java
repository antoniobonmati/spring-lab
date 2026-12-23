package springlab.whataproxycannottouch.fixed;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PriceList {

    private final String currency;

    PriceList() {
        this.currency = "EUR";
    }

    public String currency() {
        return currency;
    }
}
