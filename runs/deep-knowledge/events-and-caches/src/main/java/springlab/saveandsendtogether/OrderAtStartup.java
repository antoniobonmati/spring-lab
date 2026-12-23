package springlab.saveandsendtogether;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Places one order when the application is started with --order. */
@Component
public class OrderAtStartup implements ApplicationRunner {

    private final Orders orders;

    OrderAtStartup(Orders orders) {
        this.orders = orders;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (args.containsOption("order")) {
            orders.place("coffee");
        }
    }
}
