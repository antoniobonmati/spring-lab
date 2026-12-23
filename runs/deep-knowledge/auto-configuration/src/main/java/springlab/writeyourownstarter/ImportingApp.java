package springlab.writeyourownstarter;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Import;
import springlab.greeting.GreetingAutoConfiguration;

@SpringBootConfiguration
@EnableAutoConfiguration
@Import(GreetingAutoConfiguration.class)
public class ImportingApp {}
