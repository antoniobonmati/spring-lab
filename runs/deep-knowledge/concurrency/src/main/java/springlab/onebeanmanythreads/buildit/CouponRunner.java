package springlab.onebeanmanythreads.buildit;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class CouponRunner implements CommandLineRunner {

    private final Coupons coupons;

    CouponRunner(Coupons coupons) {
        this.coupons = coupons;
    }

    @Override
    public void run(String... args) throws InterruptedException, ExecutionException {
        List<Callable<Boolean>> two =
                List.of(() -> coupons.redeem("WELCOME", "Ana"), () -> coupons.redeem("WELCOME", "Ben"));
        try (var threads = Executors.newFixedThreadPool(2)) {
            int redeemed = 0;
            for (var result : threads.invokeAll(two)) {
                if (result.get()) redeemed++;
            }
            LoggerFactory.getLogger(CouponRunner.class).info("redeemed by {} of 2 threads", redeemed);
        }
    }
}
