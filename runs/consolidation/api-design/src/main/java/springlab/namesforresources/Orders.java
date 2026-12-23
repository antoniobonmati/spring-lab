package springlab.namesforresources;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The orders the shop has: one to start with. */
public class Orders {

    public record Order(long id, String item) {}

    private final Map<Long, Order> orders = new ConcurrentHashMap<>(Map.of(7L, new Order(7, "Mug")));

    public Order get(long id) {
        return orders.get(id);
    }

    public void delete(long id) {
        orders.remove(id);
    }
}
