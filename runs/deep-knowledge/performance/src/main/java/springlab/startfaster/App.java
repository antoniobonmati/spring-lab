package springlab.startfaster;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;

@SpringBootApplication(exclude = DataSourceAutoConfiguration.class) // this shop has no database
public class App {

    public static void main(String[] args) {
        SpringApplication.run(App.class, args);
    }
}
