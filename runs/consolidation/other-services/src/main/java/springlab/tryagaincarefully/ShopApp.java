package springlab.tryagaincarefully;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.resilience.annotation.EnableResilientMethods;

@SpringBootConfiguration
@EnableAutoConfiguration
@EnableResilientMethods
public class ShopApp {}
