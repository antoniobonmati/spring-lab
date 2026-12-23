package springlab.twobeansofonetype;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class Greeters {

    @Bean
    @Primary
    Greeter english() {
        return () -> "Hello";
    }

    @Bean
    Greeter spanish() {
        return () -> "Hola";
    }
}
