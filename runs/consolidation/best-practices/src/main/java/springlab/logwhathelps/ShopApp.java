package springlab.logwhathelps;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Import;

/** The application. Each run adds one of the three controllers. */
@SpringBootConfiguration
@EnableAutoConfiguration
@Import({Checkout.class, Bank.class})
public class ShopApp {}
