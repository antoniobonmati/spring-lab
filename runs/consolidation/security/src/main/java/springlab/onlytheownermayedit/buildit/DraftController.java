package springlab.onlytheownermayedit.buildit;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DraftController {

    @PreAuthorize(
            "@drafts.isOwner(#id, authentication.name)")
    @GetMapping("/drafts/{id}")
    String read(@PathVariable long id) {
        return "Draft " + id;
    }
}
