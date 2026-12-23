package springlab.afreshobjecteverytime;

import org.springframework.beans.factory.annotation.Lookup;

public abstract class LookupDesk implements Desk {

    @Lookup
    abstract Draft newDraft();

    @Override
    public int write() {
        Draft draft = newDraft();
        draft.add("tea");
        draft.add("cake");
        return draft.size();
    }
}
