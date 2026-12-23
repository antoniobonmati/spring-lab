package springlab.afreshobjecteverytime;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class NoteController {

    private final ObjectProvider<Note> notes;

    NoteController(ObjectProvider<Note> notes) {
        this.notes = notes;
    }

    @GetMapping("/note")
    int write() {
        Note note = notes.getObject();
        note.add("tea");
        note.add("cake");
        return note.size();
    }
}
