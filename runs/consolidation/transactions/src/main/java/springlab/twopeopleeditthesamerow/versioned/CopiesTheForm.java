package springlab.twopeopleeditthesamerow.versioned;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import springlab.twopeopleeditthesamerow.ProductForm;
import springlab.twopeopleeditthesamerow.ProductForms;

@Service
public class CopiesTheForm implements ProductForms {

    private final ProductRepository products;

    CopiesTheForm(ProductRepository products) {
        this.products = products;
    }

    @Override
    @Transactional(readOnly = true)
    public ProductForm open(long id) {
        Product product = products.findById(id).orElseThrow();
        return new ProductForm(
                product.getName(),
                product.getPrice(),
                product.getVersion());
    }

    @Override
    @Transactional
    public void save(long id, ProductForm form) {
        Product product = products.findById(id).orElseThrow();
        product.change(
                form.name(), form.price());
    }
}
