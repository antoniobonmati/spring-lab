package springlab.howmanyconnections;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AskInTransaction implements Quotes {

    private final Catalog catalog;
    private final Courier courier;

    AskInTransaction(Catalog catalog, Courier courier) {
        this.catalog = catalog;
        this.courier = courier;
    }

    @Transactional(readOnly = true)
    @Override
    public Quote quote(String item) {
        int price = catalog.price(item);
        return new Quote(price, courier.days(item)); // still inside
    }
}
