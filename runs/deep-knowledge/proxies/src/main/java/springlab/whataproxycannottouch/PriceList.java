package springlab.whataproxycannottouch;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PriceList {

    private static final Logger log = LoggerFactory.getLogger(PriceList.class);

    private final Rates rates;
    private final String currency;

    PriceList(Rates rates) {
        this.rates = rates;
        this.currency = "EUR";
    }

    public String currency() {
        log.info("running in {}", getClass().getSimpleName());
        return currency;
    }

    public final String finalCurrency() {
        log.info("running in {}", getClass().getSimpleName());
        return currency;
    }

    public final String finalPrice() {
        log.info("running in {}", getClass().getSimpleName());
        return rates.price(currency);
    }
}
