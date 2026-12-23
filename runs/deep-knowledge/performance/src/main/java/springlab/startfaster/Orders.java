package springlab.startfaster;

import org.springframework.stereotype.Service;

@Service
public class Orders {

    private final Mail mail;

    Orders(Mail mail) {
        this.mail = mail;
    }

    public String place(String item) {
        return mail.confirm(item);
    }
}
