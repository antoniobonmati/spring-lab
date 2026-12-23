package springlab.namesthatexplainthemselves.parameterrenamed;

import java.util.List;
import java.util.stream.Stream;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ProductController {

    @GetMapping("/products")
    List<String> get(@RequestParam String searchText) {
        return Stream.of("Mug", "Teapot", "Travel mug")
                .filter(name -> name.toLowerCase().contains(searchText))
                .toList();
    }
}
