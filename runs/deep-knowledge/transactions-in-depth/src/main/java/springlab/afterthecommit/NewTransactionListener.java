package springlab.afterthecommit;

import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class NewTransactionListener {

    private final NotificationRepository notifications;

    NewTransactionListener(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void on(OrderPlaced placed) {
        notifications.save(new Notification(placed.item() + " is on its way"));
        LoggerFactory.getLogger(NewTransactionListener.class).info("save() returned");
    }
}
