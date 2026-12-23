package springlab.bornuseddestroyed;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DeclaredWithBean {

    @Bean
    MailClient mailClient(Calls calls) {
        return new MailClient(calls);
    }
}
