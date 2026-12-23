package springlab.logwhathelps;

public class Checkout {

    private final Bank bank;

    public Checkout(Bank bank) {
        this.bank = bank;
    }

    public void pay(int order) {
        try {
            bank.charge(order);
        } catch (IllegalStateException refusal) {
            throw new PaymentFailed(refusal);
        }
    }
}
