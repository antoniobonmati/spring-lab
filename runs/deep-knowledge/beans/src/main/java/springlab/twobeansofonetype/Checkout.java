package springlab.twobeansofonetype;

/** Takes one gateway in its constructor. Each version asks for it in another way. */
public interface Checkout {

    PaymentGateway gateway();
}
