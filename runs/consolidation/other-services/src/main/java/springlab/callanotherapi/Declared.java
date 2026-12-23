package springlab.callanotherapi;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.service.registry.ImportHttpServices;

/** Spring writes the class that implements the interface. */
@RestController
@ImportHttpServices(group = "warehouse", types = WarehouseClient.class)
public class Declared {

    private final WarehouseClient warehouse;

    public Declared(WarehouseClient warehouse) {
        this.warehouse = warehouse;
    }

    @GetMapping("/products/{id}")
    Stock stock(@PathVariable long id) {
        return warehouse.stock(id);
    }
}
