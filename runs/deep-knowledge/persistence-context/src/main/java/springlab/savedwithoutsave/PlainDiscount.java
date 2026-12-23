package springlab.savedwithoutsave;

import org.springframework.stereotype.Service;

@Service
public class PlainDiscount implements Discount {

    private final ProductRepository products;

    PlainDiscount(ProductRepository products) {
        this.products = products;
    }

    @Override
    public int salePrice(long id) {
        Product product = products.findById(id).orElseThrow();
        product.setPrice(product.getPrice() - 2);
        return product.getPrice();
    }
}
