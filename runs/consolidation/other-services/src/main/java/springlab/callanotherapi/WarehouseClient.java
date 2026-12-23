package springlab.callanotherapi;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;

public interface WarehouseClient {

    @GetExchange("/stock/{id}")
    Stock stock(@PathVariable long id);
}
