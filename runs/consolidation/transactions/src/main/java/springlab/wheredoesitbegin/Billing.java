package springlab.wheredoesitbegin;

import org.springframework.stereotype.Component;

/** Sends the invoice. Today it cannot. */
@Component
public class Billing {

    public void invoice(String student) {
        throw new IllegalStateException("Billing is down");
    }
}
