package springlab.twopeopleeditthesamerow;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ProductController {

    private final ProductForms products;

    ProductController(ProductForms products) {
        this.products = products;
    }

    @GetMapping("/products/{id}")
    ProductForm open(@PathVariable long id) {
        return products.open(id);
    }

    @PutMapping("/products/{id}")
    void save(@PathVariable long id, @RequestBody ProductForm form) {
        products.save(id, form);
    }
}
