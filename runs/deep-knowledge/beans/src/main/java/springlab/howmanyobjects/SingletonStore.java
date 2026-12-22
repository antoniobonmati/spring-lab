package springlab.howmanyobjects;

import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SingletonStore {

    @Bean
    CartStore cartStore(AtomicInteger created) {
        return new CartStore(created.incrementAndGet());
    }
}
