package springlab.whataproxycannottouch.fixed;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class CurrencyRunner implements CommandLineRunner {

    private final PriceList prices;

    CurrencyRunner(PriceList prices) {
        this.prices = prices;
    }

    @Override
    public void run(String... args) {
        System.out.println("currency: " + prices.currency());
    }
}
