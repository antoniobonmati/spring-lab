package springlab.telltheothers;

import org.springframework.context.ApplicationEvent;

public class RatesLoaded extends ApplicationEvent {

    public RatesLoaded(Object source) {
        super(source);
    }
}
