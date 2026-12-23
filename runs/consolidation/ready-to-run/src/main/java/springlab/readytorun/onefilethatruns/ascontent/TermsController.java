package springlab.readytorun.onefilethatruns.ascontent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.core.io.ClassPathResource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TermsController {

    @GetMapping("/terms")
    String terms() throws IOException {
        var terms = new ClassPathResource("terms.txt");
        return terms.getContentAsString(StandardCharsets.UTF_8);
    }
}
