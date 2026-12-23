package springlab.writeyourownaspect.onclass;

import org.springframework.stereotype.Service;
import springlab.writeyourownaspect.Logged;

@Service
@Logged
public class OrderService {

    public void place() {}

    public void cancel() {}
}
