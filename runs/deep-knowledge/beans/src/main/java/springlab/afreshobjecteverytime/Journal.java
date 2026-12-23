package springlab.afreshobjecteverytime;

import java.util.ArrayList;
import java.util.List;

/** Every Draft ever made, with the calls each one received. */
public class Journal {

    private final List<List<String>> drafts = new ArrayList<>();

    int newDraft() {
        drafts.add(new ArrayList<>());
        return drafts.size();
    }

    void note(int draft, String call) {
        drafts.get(draft - 1).add(call);
    }

    List<List<String>> drafts() {
        return drafts.stream().map(List::copyOf).toList();
    }
}
