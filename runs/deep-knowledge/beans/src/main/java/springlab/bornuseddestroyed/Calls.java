package springlab.bornuseddestroyed;

import java.util.ArrayList;
import java.util.List;

/** What was called, in order. */
public class Calls {

    private final List<String> names = new ArrayList<>();

    public void add(String name) {
        names.add(name);
    }

    public List<String> names() {
        return List.copyOf(names);
    }
}
