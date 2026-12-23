package springlab.testaplainclass.buildit;

public class Renewal {

    /** A loan can be renewed twice. */
    public boolean allowed(int timesRenewed) {
        return timesRenewed < 2;
    }
}
