package springlab.setalimitonwaiting.buildit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class BookController {

    private final RestClient prices;

    public BookController(RestClient.Builder builder, @Value("${prices.url}") String url) {
        this.prices = builder.baseUrl(url).build();
    }

    @GetMapping("/books/1")
    String book() {
        try {
            int price = prices.get().uri("/slow-price").retrieve().body(Integer.class);
            return "Dune, " + price;
        } catch (ResourceAccessException tooSlow) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No price now");
        }
    }
}
