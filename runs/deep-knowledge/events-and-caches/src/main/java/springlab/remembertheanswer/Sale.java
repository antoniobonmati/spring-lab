package springlab.remembertheanswer;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Sale {

    private final Prices prices;

    Sale(Prices prices) {
        this.prices = prices;
    }

    @Transactional
    public void start() {
        prices.change("coffee", 8);
        // The rest of the sale is saved here. Nothing is committed yet.
    }
}
