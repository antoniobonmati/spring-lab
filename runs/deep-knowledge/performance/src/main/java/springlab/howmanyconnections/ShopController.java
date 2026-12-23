package springlab.howmanyconnections;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ShopController {

    private final Quotes quotes;
    private final Catalog catalog;

    ShopController(Quotes quotes, Catalog catalog) {
        this.quotes = quotes;
        this.catalog = catalog;
    }

    @GetMapping("/quotes/{item}")
    public Quotes.Quote quote(@PathVariable String item) {
        return quotes.quote(item);
    }

    @GetMapping("/stock/{item}")
    public int stock(@PathVariable String item) {
        return catalog.stock(item); // one query
    }
}
