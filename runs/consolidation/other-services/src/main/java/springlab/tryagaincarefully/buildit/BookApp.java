package springlab.tryagaincarefully.buildit;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.resilience.annotation.EnableResilientMethods;

@SpringBootConfiguration
@EnableAutoConfiguration
@EnableResilientMethods
@Import({BookOrders.class, SupplierController.class})
public class BookApp {}
