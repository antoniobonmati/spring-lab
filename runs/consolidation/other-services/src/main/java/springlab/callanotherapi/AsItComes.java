package springlab.callanotherapi;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

@RestController
public class AsItComes {

    private final RestClient warehouse;

    public AsItComes(RestClient.Builder builder, @Value("${warehouse.url}") String url) {
        this.warehouse = builder.baseUrl(url).build();
    }

    @GetMapping("/products/{id}")
    Stock stock(@PathVariable long id) {
        return warehouse.get().uri("/stock/{id}", id).retrieve().body(Stock.class);
    }
}
