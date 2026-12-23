package springlab.howmanyconnections;

import org.springframework.stereotype.Service;

@Service
public class ReadThenAsk implements Quotes {

    private final Catalog catalog;
    private final Courier courier;

    ReadThenAsk(Catalog catalog, Courier courier) {
        this.catalog = catalog;
        this.courier = courier;
    }

    @Override
    public Quote quote(String item) {
        int price = catalog.price(item); // its transaction ends here
        return new Quote(price, courier.days(item));
    }
}
