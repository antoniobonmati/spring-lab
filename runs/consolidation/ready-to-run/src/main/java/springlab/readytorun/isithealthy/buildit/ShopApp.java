package springlab.readytorun.isithealthy.buildit;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;

// The database starter is for the lesson's own application only.
@SpringBootApplication(exclude = DataSourceAutoConfiguration.class)
public class ShopApp {}
