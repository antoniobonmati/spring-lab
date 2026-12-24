package springlab.tryagaincarefully.buildit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

// A class of its own: a call from inside BookOrders would not be retried.
@Component
public class Supplier {

    private final RestClient supplier;

    public Supplier(RestClient.Builder builder, @Value("${supplier.url}") String url) {
        this.supplier = builder.baseUrl(url).build();
    }

    @Retryable(includes = HttpServerErrorException.class, delay = 100)
    public void order(String order, long book) {
        supplier.post().uri("/supplier/orders?book={book}", book)
                .header("Idempotency-Key", order) // the same on every try
                .retrieve()
                .toBodilessEntity();
    }
}
