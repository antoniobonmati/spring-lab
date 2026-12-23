package springlab.letthebrowserin.buildit;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookController {

    @GetMapping("/books")
    List<String> books() {
        return List.of("Dune");
    }
}
