package springlab.apackageforeachfeature.open.orders;

import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class OrderRepository {

    public List<Order> findAll() {
        return List.of(new Order(40, false), new Order(20, false), new Order(30, true));
    }
}
