package springlab.tryagaincarefully.buildit;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** The other side: it remembers keys, and loses its first two answers. */
@RestController
@RequestMapping("/supplier/orders")
public class SupplierController {

    private final Set<String> orders = ConcurrentHashMap.newKeySet();
    private final AtomicInteger requests = new AtomicInteger();

    @PostMapping
    void order(@RequestHeader("Idempotency-Key") String key) {
        orders.add(key);
        if (requests.incrementAndGet() <= 2) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    @GetMapping
    int count() {
        return orders.size();
    }
}
