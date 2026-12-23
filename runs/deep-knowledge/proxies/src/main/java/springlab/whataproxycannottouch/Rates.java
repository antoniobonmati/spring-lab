package springlab.whataproxycannottouch;

import org.springframework.stereotype.Component;

@Component
public class Rates {

    String price(String currency) {
        return "3 " + currency;
    }
}
