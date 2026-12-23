package springlab.writeyourownaspect.oninterface;

import org.springframework.stereotype.Service;

@Service
public class OrderService implements Orders {

    @Override
    public void place() {}

    @Override
    public void cancel() {}
}
