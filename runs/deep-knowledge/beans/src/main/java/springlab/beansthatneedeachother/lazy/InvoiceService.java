package springlab.beansthatneedeachother.lazy;

import org.springframework.stereotype.Service;

@Service
public class InvoiceService {

    private final OrderService orders;

    InvoiceService(OrderService orders) {
        this.orders = orders;
    }

    String print(int order) {
        return "Invoice for " + orders.describe(order);
    }
}
