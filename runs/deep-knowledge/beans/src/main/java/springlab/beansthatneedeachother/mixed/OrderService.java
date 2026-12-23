package springlab.beansthatneedeachother.mixed;

import org.springframework.stereotype.Service;

@Service
public class OrderService {

    private final InvoiceService invoices;

    OrderService(InvoiceService invoices) {
        this.invoices = invoices;
    }
}
