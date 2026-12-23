package springlab.savedwithoutsave;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransactionalDiscount implements Discount {

    private final ProductRepository products;

    TransactionalDiscount(ProductRepository products) {
        this.products = products;
    }

    @Override
    @Transactional
    public int salePrice(long id) {
        Product product = products.findById(id).orElseThrow();
        product.setPrice(product.getPrice() - 2);
        return product.getPrice();
    }
}
