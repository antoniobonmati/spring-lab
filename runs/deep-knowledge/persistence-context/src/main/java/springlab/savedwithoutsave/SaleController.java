package springlab.savedwithoutsave;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SaleController {

    private final Discount discount;
    private final Visits visits;

    SaleController(Discount discount, Visits visits) {
        this.discount = discount;
        this.visits = visits;
    }

    @GetMapping("/products/{id}/sale-price")
    int salePrice(@PathVariable long id) {
        int price = discount.salePrice(id);
        visits.count("sale price of product " + id);
        return price;
    }
}
