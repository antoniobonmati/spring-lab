package springlab.beansthatneedeachother.constructors;

import org.springframework.stereotype.Service;

@Service
public class InvoiceService {

    private final OrderService orders;

    InvoiceService(OrderService orders) {
        this.orders = orders;
    }
}
