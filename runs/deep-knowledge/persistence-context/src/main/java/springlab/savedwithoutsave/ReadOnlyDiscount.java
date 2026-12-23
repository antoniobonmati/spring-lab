package springlab.savedwithoutsave;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReadOnlyDiscount implements Discount {

    private final ProductRepository products;

    ReadOnlyDiscount(ProductRepository products) {
        this.products = products;
    }

    @Override
    @Transactional(readOnly = true)
    public int salePrice(long id) {
        Product product = products.findById(id).orElseThrow();
        product.setPrice(product.getPrice() - 2);
        return product.getPrice();
    }
}
