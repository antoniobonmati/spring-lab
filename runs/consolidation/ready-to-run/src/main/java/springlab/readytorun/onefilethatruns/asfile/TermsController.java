package springlab.readytorun.onefilethatruns.asfile;

import java.io.IOException;
import java.nio.file.Files;

import org.springframework.core.io.ClassPathResource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TermsController {

    @GetMapping("/terms")
    String terms() throws IOException {
        var terms = new ClassPathResource("terms.txt");
        return Files.readString(terms.getFile().toPath());
    }
}
