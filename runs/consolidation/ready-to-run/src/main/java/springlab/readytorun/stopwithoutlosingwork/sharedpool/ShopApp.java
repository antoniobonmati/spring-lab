package springlab.readytorun.stopwithoutlosingwork.sharedpool;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.context.annotation.Import;
import springlab.readytorun.stopwithoutlosingwork.Receipts;

@SpringBootApplication(exclude = DataSourceAutoConfiguration.class)
@Import(Receipts.class)
public class ShopApp {

    public static void main(String[] args) {
        SpringApplication.run(ShopApp.class, args);
    }
}
