package springlab.readytorun.putitinacontainer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;

// The database starter is for "Is it healthy?" only.
@SpringBootApplication(exclude = DataSourceAutoConfiguration.class)
public class ShopApp {

    public static void main(String[] args) {
        SpringApplication.run(ShopApp.class, args);
    }
}
