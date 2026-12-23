package springlab.remembertheanswer;

import java.util.concurrent.CompletableFuture;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class PriceRunner implements CommandLineRunner {

    private final Prices prices;
    private final TransactionTemplate transaction;

    PriceRunner(Prices prices, TransactionTemplate transaction) {
        this.prices = prices;
        this.transaction = transaction;
    }

    @Override
    public void run(String... args) {
        transaction.executeWithoutResult(status -> {
            prices.change("coffee", 8);
            // A customer, on another thread, before the commit.
            CompletableFuture.supplyAsync(() -> prices.price("coffee")).join();
        });
        LoggerFactory.getLogger(PriceRunner.class).info("price now: {}", prices.price("coffee"));
    }
}
