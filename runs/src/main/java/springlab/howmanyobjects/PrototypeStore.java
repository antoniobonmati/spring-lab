package springlab.howmanyobjects;

import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;

@Configuration
public class PrototypeStore {

    @Bean
    @Scope("prototype")
    CartStore cartStore(AtomicInteger created) {
        return new CartStore(created.incrementAndGet());
    }
}
