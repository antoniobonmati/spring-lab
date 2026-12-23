package springlab.logwhathelps;

public class PaymentFailed extends RuntimeException {

    PaymentFailed(Throwable cause) {
        super("Payment not accepted", cause);
    }
}
