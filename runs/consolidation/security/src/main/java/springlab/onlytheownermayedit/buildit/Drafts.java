package springlab.onlytheownermayedit.buildit;

import java.util.Map;
import org.springframework.stereotype.Component;

@Component("drafts")
public class Drafts {

    private final Map<Long, String> owners = Map.of(1L, "ana", 2L, "ben");

    public boolean isOwner(long id, String name) {
        return name.equals(owners.get(id));
    }
}
