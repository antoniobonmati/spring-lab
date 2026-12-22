package springlab.howmanyobjects;

import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

/** The lesson's application. It needs one of the three store configurations beside it. */
@SpringBootConfiguration
@EnableAutoConfiguration
@Import({CartController.class, CartPanel.class, CartHeader.class})
public class CartApp {

    /** Counts the stores Spring creates in this container. */
    @Bean
    AtomicInteger created() {
        return new AtomicInteger();
    }
}
