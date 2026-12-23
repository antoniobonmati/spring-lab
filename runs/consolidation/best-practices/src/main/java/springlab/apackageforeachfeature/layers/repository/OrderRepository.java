package springlab.apackageforeachfeature.layers.repository;

import java.util.List;
import springlab.apackageforeachfeature.layers.model.Order;
import org.springframework.stereotype.Repository;

@Repository
public class OrderRepository {

    public List<Order> findAll() {
        return List.of(new Order(40, false), new Order(20, false), new Order(30, true));
    }
}
