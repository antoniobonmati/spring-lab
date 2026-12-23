package springlab.threadsthatcostlittle;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

@RestController
public class Shop {

    private final JdbcClient jdbc;
    private final RestClient prices;

    Shop(JdbcClient jdbc, @Value("${prices.url}") String pricesUrl) {
        this.jdbc = jdbc;
        this.prices = RestClient.create(pricesUrl);
    }

    @GetMapping("/orders")
    int orders() {
        return jdbc.sql("select count(*) from orders").query(Integer.class).single();
    }

    @GetMapping("/price")
    String price() {
        return prices.get().uri("/price").retrieve().body(String.class);
    }
}
