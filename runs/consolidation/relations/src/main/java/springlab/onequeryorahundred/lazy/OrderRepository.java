package springlab.onequeryorahundred.lazy;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findAllByOrderById();

    @Query("select o from Order o join fetch o.customer order by o.id")
    List<Order> findAllWithCustomer();

    @EntityGraph(attributePaths = "customer")
    List<Order> findByOrderById();
}
