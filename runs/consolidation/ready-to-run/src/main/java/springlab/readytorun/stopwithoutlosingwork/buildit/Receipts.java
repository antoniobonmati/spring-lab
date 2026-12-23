package springlab.readytorun.stopwithoutlosingwork.buildit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class Receipts {

    private static final Logger log = LoggerFactory.getLogger(Receipts.class);

    private final String slowUrl;

    Receipts(@Value("${slow.url}") String slowUrl) {
        this.slowUrl = slowUrl;
    }

    @Async
    public void write(String order) {
        // Stands for the slow work: an address that takes a while to answer.
        RestClient.create(slowUrl).get().retrieve().toBodilessEntity();
        log.info("Receipt written for {}", order);
    }
}
