package springlab.writeyourownaspect.onmethod;

import org.springframework.stereotype.Service;
import springlab.writeyourownaspect.Logged;

@Service
public class OrderService {

    @Logged
    public void place() {}

    public void cancel() {}
}
