package springlab.telltheothers;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

@Component
public class AuditLog implements ApplicationListener<RatesLoaded> {

    private static final Logger log = LoggerFactory.getLogger(AuditLog.class);

    @Override
    public void onApplicationEvent(RatesLoaded loaded) {
        log.info("AuditLog writes it down");
    }
}
