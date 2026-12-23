package springlab.afterthecommit;

import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class SaveListener {

    private final NotificationRepository notifications;

    SaveListener(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @TransactionalEventListener // AFTER_COMMIT unless you say otherwise
    public void on(OrderPlaced placed) {
        notifications.save(new Notification(placed.item() + " is on its way"));
        LoggerFactory.getLogger(SaveListener.class).info("save() returned");
    }
}
