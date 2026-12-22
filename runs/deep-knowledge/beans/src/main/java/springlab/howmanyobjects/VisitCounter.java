package springlab.howmanyobjects;

import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

@Component
@Scope("prototype")
public class VisitCounter {

    private final AtomicInteger visits = new AtomicInteger();

    public int next() {
        return visits.incrementAndGet();
    }
}
