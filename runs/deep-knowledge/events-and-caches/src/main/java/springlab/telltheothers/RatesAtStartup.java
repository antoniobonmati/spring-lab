package springlab.telltheothers;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
public class RatesAtStartup implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(RatesAtStartup.class);

    private final ApplicationEventPublisher events;

    RatesAtStartup(ApplicationEventPublisher events) {
        this.events = events;
    }

    @Override
    public void run(ApplicationArguments args) {
        log.info("RatesAtStartup publishes RatesLoaded");
        events.publishEvent(new RatesLoaded(this));
    }
}
