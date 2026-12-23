package springlab.onlytheownermayedit;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OwnerOnly {

    private final Notes notes;

    OwnerOnly(Notes notes) {
        this.notes = notes;
    }

    // "notes" is the bean that knows the owners.
    @PreAuthorize(
            "@notes.isOwner(#id, authentication.name)")
    @PutMapping("/notes/{id}")
    void edit(@PathVariable long id, @RequestBody String text) {
        notes.edit(id, text);
    }
}
