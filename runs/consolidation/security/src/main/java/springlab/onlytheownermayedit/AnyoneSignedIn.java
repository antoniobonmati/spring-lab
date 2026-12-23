package springlab.onlytheownermayedit;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AnyoneSignedIn {

    private final Notes notes;

    AnyoneSignedIn(Notes notes) {
        this.notes = notes;
    }

    @PutMapping("/notes/{id}")
    void edit(@PathVariable long id, @RequestBody String text) {
        notes.edit(id, text);
    }
}
