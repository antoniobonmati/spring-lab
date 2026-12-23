package springlab.startfaster;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class Mail {

    private final String host;

    Mail(@Value("${mail.host}") String host) {
        this.host = host;
    }

    public String confirm(String item) {
        return item + " confirmed through " + host;
    }
}
