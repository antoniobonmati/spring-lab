package springlab.onetomany;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class CountAtStartup implements ApplicationRunner {

    private final OrderService orders;

    CountAtStartup(OrderService orders) {
        this.orders = orders;
    }

    @Override
    public void run(ApplicationArguments args) {
        Order order = orders.find(1);
        System.out.println(order.getLines().size());
    }
}
