package springlab.afreshobjecteverytime;

public class ProxyDesk implements Desk {

    private final Draft draft;

    ProxyDesk(Draft draft) {
        this.draft = draft;
    }

    @Override
    public int write() {
        draft.add("tea");
        draft.add("cake");
        return draft.size();
    }
}
