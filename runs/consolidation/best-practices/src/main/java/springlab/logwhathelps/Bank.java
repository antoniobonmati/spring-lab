package springlab.logwhathelps;

/** Refuses this card. */
public class Bank {

    void charge(int order) {
        throw new IllegalStateException("card expired");
    }
}
