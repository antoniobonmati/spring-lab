package springlab.callanotherapi.buildit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class BookController {

    record Price(int price) {}

    record Book(String title, int price) {}

    private final RestClient prices;

    public BookController(RestClient.Builder builder, @Value("${prices.url}") String url) {
        this.prices = builder.baseUrl(url).build();
    }

    @GetMapping("/books/{id}")
    Book book(@PathVariable long id) {
        Price price = prices.get().uri("/prices/{id}", id)
                .retrieve()
                .onStatus(status -> status == HttpStatus.NOT_FOUND, (request, response) -> {
                    throw new ResponseStatusException(HttpStatus.NOT_FOUND);
                })
                .body(Price.class);
        return new Book("Dune", price.price());
    }
}
