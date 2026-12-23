package springlab.whatiswrappedaroundyourbean;

import java.util.Arrays;
import org.springframework.aop.framework.Advised;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class PriceRunner implements CommandLineRunner {

    private final PriceService prices;

    PriceRunner(PriceService prices) {
        this.prices = prices;
    }

    @Override
    public void run(String... args) {
        System.out.println(prices.getClass().getSimpleName());
        Arrays.stream(((Advised) prices).getAdvisors())
                .forEach(advisor -> System.out.println("  " + advisor.getAdvice().getClass().getSimpleName()));
        prices.price("tea");
        prices.price("tea");
    }
}
