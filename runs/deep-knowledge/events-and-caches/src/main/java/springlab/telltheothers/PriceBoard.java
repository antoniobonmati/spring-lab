package springlab.telltheothers;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class PriceBoard {

    private static final Logger log = LoggerFactory.getLogger(PriceBoard.class);

    @EventListener
    public void on(RatesLoaded loaded) {
        log.info("PriceBoard shows the new rates");
    }
}
