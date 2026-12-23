package springlab.telltheothers;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
public class RatesLoader {

    private static final Logger log = LoggerFactory.getLogger(RatesLoader.class);

    private final ApplicationEventPublisher events;

    RatesLoader(ApplicationEventPublisher events) {
        this.events = events;
    }

    @PostConstruct
    void load() {
        log.info("RatesLoader publishes RatesLoaded");
        events.publishEvent(new RatesLoaded(this));
    }
}
