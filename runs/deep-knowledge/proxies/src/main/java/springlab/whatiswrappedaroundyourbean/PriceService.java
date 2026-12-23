package springlab.whatiswrappedaroundyourbean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PriceService {

    private static final Logger log = LoggerFactory.getLogger(PriceService.class);

    @Cacheable("prices")
    @Transactional
    public String price(String item) {
        log.info("your method runs");
        return "3 euros";
    }
}
