package springlab.groupsettingsinarecord.buildit;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LibraryController {

    private final LibrarySettings settings;

    LibraryController(LibrarySettings settings) {
        this.settings = settings;
    }

    @GetMapping("/library")
    String library() {
        return settings.name() + ": loans last " + settings.days() + " days";
    }
}
