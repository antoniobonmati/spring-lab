package springlab.startfasterbuildit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

@Component
@Lazy(false) // made at startup even when everything else waits
public class Mail {

    Mail(@Value("${mail.host}") String host) {}
}
