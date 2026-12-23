package springlab.writeyourownaspect.oninterface;

import springlab.writeyourownaspect.Logged;

public interface Orders {

    @Logged
    void place();

    void cancel();
}
