package springlab.yourfirstmigration;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;

/**
 * An application with a database.
 * Flyway runs its migrations while it starts.
 */
@SpringBootConfiguration
@EnableAutoConfiguration
public class ShopApp {}
