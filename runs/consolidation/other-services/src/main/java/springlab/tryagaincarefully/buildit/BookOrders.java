package springlab.tryagaincarefully.buildit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

@RestController
public class BookOrders {

    private final RestClient supplier;

    public BookOrders(RestClient.Builder builder, @Value("${supplier.url}") String url) {
        this.supplier = builder.baseUrl(url).build();
    }

    @PostMapping("/books/{id}/order")
    @Retryable(includes = HttpServerErrorException.class, delay = 100)
    public void order(@PathVariable long id) {
        supplier.post().uri("/supplier/orders")
                .header("Idempotency-Key", "book-" + id)
                .retrieve()
                .toBodilessEntity();
    }
}
