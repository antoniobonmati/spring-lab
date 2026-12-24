package springlab.tryagaincarefully.buildit;

import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookOrders {

    private final Supplier supplier;

    public BookOrders(Supplier supplier) {
        this.supplier = supplier;
    }

    @PostMapping("/books/{id}/order")
    public void order(@PathVariable long id) {
        // Made once for this order, before the call that is retried. A real shop saves it first.
        String order = UUID.randomUUID().toString();
        supplier.order(order, id);
    }
}
