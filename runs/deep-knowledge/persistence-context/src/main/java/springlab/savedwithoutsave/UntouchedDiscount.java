package springlab.savedwithoutsave;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UntouchedDiscount implements Discount {

    private final ProductRepository products;

    UntouchedDiscount(ProductRepository products) {
        this.products = products;
    }

    @Override
    @Transactional(readOnly = true)
    public int salePrice(long id) {
        // The sale price is an answer, not a change: the entity is only read.
        return products.findById(id).orElseThrow().getPrice() - 2;
    }
}
