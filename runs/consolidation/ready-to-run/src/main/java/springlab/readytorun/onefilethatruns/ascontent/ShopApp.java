package springlab.readytorun.onefilethatruns.ascontent;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;

// The database starter is for "Is it healthy?" only.
@SpringBootApplication(exclude = DataSourceAutoConfiguration.class)
public class ShopApp {

    public static void main(String[] args) {
        org.springframework.boot.SpringApplication.run(ShopApp.class, args);
    }
}
