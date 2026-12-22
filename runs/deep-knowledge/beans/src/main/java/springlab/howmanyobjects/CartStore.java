package springlab.howmanyobjects;

import java.util.ArrayList;
import java.util.List;

public class CartStore {

    private final int number;
    private final List<String> items = new ArrayList<>();

    public CartStore(int number) {
        this.number = number;
    }

    public void add(String item) {
        items.add(item);
    }

    public int count() {
        return items.size();
    }

    public int number() {
        return number;
    }
}
