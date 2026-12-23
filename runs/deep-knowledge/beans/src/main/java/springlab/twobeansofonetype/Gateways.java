package springlab.twobeansofonetype;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Gateways {

    @Bean
    PaymentGateway stripe() {
        return new Gateway("stripe");
    }

    @Bean
    PaymentGateway paypal() {
        return new Gateway("paypal");
    }
}
