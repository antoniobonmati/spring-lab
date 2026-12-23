package springlab.runitlater.buildit;

import java.util.concurrent.CountDownLatch;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class Welcome {

    @Async
    public void mail(int number, CountDownLatch everybodyAsked) throws InterruptedException {
        everybodyAsked.await(); // a slow mail server
        LoggerFactory.getLogger(Welcome.class).info("mail {} sent", number);
    }
}
