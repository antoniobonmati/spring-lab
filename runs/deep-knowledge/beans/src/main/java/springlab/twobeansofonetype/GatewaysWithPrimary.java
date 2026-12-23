package springlab.twobeansofonetype;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class GatewaysWithPrimary {

    @Bean
    PaymentGateway stripe() {
        return new Gateway("stripe");
    }

    @Bean
    @Primary
    PaymentGateway paypal() {
        return new Gateway("paypal");
    }
}
