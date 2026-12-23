package springlab.wheredoesitbegin.buildit;

import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ImportController {

    private final ImportService imports;

    ImportController(ImportService imports) {
        this.imports = imports;
    }

    @PostMapping("/books/import")
    void importAll(@RequestParam List<String> title) {
        imports.importAll(title);
    }
}
