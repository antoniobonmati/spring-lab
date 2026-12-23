package springlab.setalimitonwaiting;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class ProductController {

    private final RestClient warehouse;

    public ProductController(RestClient.Builder builder, @Value("${warehouse.url}") String url) {
        this.warehouse = builder.baseUrl(url).build();
    }

    @GetMapping("/products/{id}")
    String product(@PathVariable long id) {
        try {
            return warehouse.get().uri("/stock/{id}", id).retrieve().body(String.class);
        } catch (ResourceAccessException noAnswer) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Try later");
        }
    }

    /** Never calls the warehouse. */
    @GetMapping("/about")
    String about() {
        return "We sell mugs.";
    }
}
