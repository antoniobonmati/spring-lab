package springlab.afterthecommit;

import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class OrderRunner implements CommandLineRunner {

    private final Orders orders;
    private final NotificationRepository notifications;

    OrderRunner(Orders orders, NotificationRepository notifications) {
        this.orders = orders;
        this.notifications = notifications;
    }

    @Override
    public void run(String... args) {
        orders.place("coffee");
        LoggerFactory.getLogger(OrderRunner.class).info("notifications: {}", notifications.count());
    }
}
