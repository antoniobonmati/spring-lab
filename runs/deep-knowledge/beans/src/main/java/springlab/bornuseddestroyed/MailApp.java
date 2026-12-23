package springlab.bornuseddestroyed;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Bean;

/** The lesson's application. It needs one declaration of the MailClient beside it. */
@SpringBootConfiguration
@EnableAutoConfiguration
public class MailApp {

    @Bean
    Calls calls() {
        return new Calls();
    }

    /** Uses the client once, as soon as the application has started. */
    @Bean
    ApplicationRunner welcome(MailClient mail) {
        return args -> mail.send("Welcome");
    }
}
