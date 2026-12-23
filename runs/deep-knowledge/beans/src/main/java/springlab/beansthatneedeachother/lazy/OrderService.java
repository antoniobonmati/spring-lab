package springlab.beansthatneedeachother.lazy;

import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

@Service
public class OrderService {

    private final InvoiceService invoices;

    OrderService(@Lazy InvoiceService invoices) {
        this.invoices = invoices;
    }

    String invoice(int order) {
        return invoices.print(order);
    }

    String describe(int order) {
        return "order " + order;
    }
}
