package springlab.onerowoneobject;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Prices {

    private final ProductRepository products;
    private final EntityManager entities;

    Prices(ProductRepository products, EntityManager entities) {
        this.products = products;
        this.entities = entities;
    }

    @Transactional
    public Seen readTwice(long id, Way way, Runnable meanwhile) {
        Product first = products.findById(id).orElseThrow();
        int price = first.getPrice();

        // Another transaction sets the price to 12, and commits.
        meanwhile.run();

        Product again = switch (way) {
            case BY_ID -> products.findById(id).orElseThrow();
            case BY_QUERY -> products.queryById(id);
            case BY_PRICE -> products.findByPrice(12).getFirst();
            case REFRESH -> {
                entities.refresh(first);
                yield first;
            }
        };
        return new Seen(price, again.getPrice(), again == first);
    }
}
