package springlab.twopeopleeditthesamerow.versioned;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import springlab.twopeopleeditthesamerow.ProductForm;

@Service
public class SavesTheVersion extends CopiesTheForm {

    private final ProductRepository products;

    SavesTheVersion(ProductRepository products) {
        super(products);
        this.products = products;
    }

    @Override
    @Transactional
    public void save(long id, ProductForm form) {
        // The version is the one the browser was given.
        products.save(new Product(
                id,
                form.name(),
                form.price(),
                form.version()));
    }
}
