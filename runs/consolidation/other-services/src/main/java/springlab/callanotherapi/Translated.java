package springlab.callanotherapi;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class Translated {

    private final RestClient warehouse;

    public Translated(RestClient.Builder builder, @Value("${warehouse.url}") String url) {
        this.warehouse = builder.baseUrl(url).build();
    }

    @GetMapping("/products/{id}")
    Stock stock(@PathVariable long id) {
        return warehouse.get().uri("/stock/{id}", id)
                .retrieve()
                .onStatus(status -> status == HttpStatus.NOT_FOUND, (request, response) -> {
                    // Their "not found" is our "not found": say it on purpose.
                    throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No such product");
                })
                .body(Stock.class);
    }
}
