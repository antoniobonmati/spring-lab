package springlab.runitlater.buildit;

import java.util.concurrent.CountDownLatch;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;

@Component
public class SignUps implements CommandLineRunner {

    private final Welcome welcome;

    SignUps(Welcome welcome) {
        this.welcome = welcome;
    }

    @Override
    public void run(String... args) throws InterruptedException {
        var everybodyAsked = new CountDownLatch(1);
        for (int number = 1; number <= 5; number++) {
            try {
                welcome.mail(number, everybodyAsked);
            } catch (TaskRejectedException full) {
                LoggerFactory.getLogger(SignUps.class).warn("mail {} refused", number);
            }
        }
        everybodyAsked.countDown();
    }
}
