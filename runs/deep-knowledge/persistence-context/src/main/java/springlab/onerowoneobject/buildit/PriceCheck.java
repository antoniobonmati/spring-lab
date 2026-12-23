package springlab.onerowoneobject.buildit;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import springlab.onerowoneobject.Product;
import springlab.onerowoneobject.ProductRepository;

@Service
public class PriceCheck {

    private final ProductRepository products;
    private final EntityManager entities;
    private final PriceRaiser raiser;

    PriceCheck(ProductRepository products, EntityManager entities, PriceRaiser raiser) {
        this.products = products;
        this.entities = entities;
        this.raiser = raiser;
    }

    @Transactional
    public String check(long id) {
        Product product = products.findById(id).orElseThrow();
        int first = product.getPrice();
        raiser.raise(id);
        entities.refresh(product); // one row is read again, the rest of the context stays
        return "first " + first + ", again " + product.getPrice();
    }
}
