package springlab.onlytheownermayedit;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/** Two notes, each with its owner. */
@Component("notes")
public class Notes {

    record Note(String owner, String text) {}

    private final Map<Long, Note> notes = new ConcurrentHashMap<>(Map.of(
            1L, new Note("ana", "Call the dentist"),
            2L, new Note("ben", "Buy milk")));

    public boolean isOwner(long id, String name) {
        return notes.containsKey(id) && notes.get(id).owner().equals(name);
    }

    public String text(long id) {
        return notes.get(id).text();
    }

    public void edit(long id, String text) {
        notes.computeIfPresent(id, (key, note) -> new Note(note.owner(), text));
    }
}
