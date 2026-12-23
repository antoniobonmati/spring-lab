package springlab.writeyourownstarter;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Bean;
import springlab.greeting.Greeter;

@SpringBootConfiguration
@EnableAutoConfiguration
public class AppWithGreeter {

    @Bean
    Greeter frenchGreeter() {
        return () -> "Bonjour";
    }
}
