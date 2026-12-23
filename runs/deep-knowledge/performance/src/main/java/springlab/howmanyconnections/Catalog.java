package springlab.howmanyconnections;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Catalog {

    private final ProductRepository products;

    Catalog(ProductRepository products) {
        this.products = products;
    }

    @Transactional(readOnly = true)
    public int price(String item) {
        return products.findById(item).orElseThrow().getPrice();
    }

    @Transactional(readOnly = true)
    public int stock(String item) {
        return products.findById(item).orElseThrow().getStock();
    }
}
