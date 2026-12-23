package springlab.afreshobjecteverytime;

import org.springframework.beans.factory.ObjectProvider;

public class ProviderDesk implements Desk {

    private final ObjectProvider<Draft> drafts;

    ProviderDesk(ObjectProvider<Draft> drafts) {
        this.drafts = drafts;
    }

    @Override
    public int write() {
        Draft draft = drafts.getObject();
        draft.add("tea");
        draft.add("cake");
        return draft.size();
    }
}
